package com.dota2coach.api.service;

import com.dota2coach.analysis.evolution.AreaTrendCalculator;
import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.FocusGoalChecker;
import com.dota2coach.analysis.evolution.XRayEvolution;
import com.dota2coach.analysis.evolution.XRayEvolutionCalculator;
import com.dota2coach.analysis.metric.ProfileXRay;
import com.dota2coach.analysis.metric.XRayCalculator;
import com.dota2coach.analysis.report.XRayMarkdownRenderer;
import com.dota2coach.coachai.prompt.CoachPromptFactory;
import com.dota2coach.coachai.prompt.FocusGoalBlock;
import com.dota2coach.collector.service.ProfileSnapshotService;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.ProfileSnapshot;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Gera e guarda um Raio-X e, se pedido, o diagnóstico do coach. Usado pelo comando de linha de comando e pelos jobs
 * que o navegador começa.
 */
@Service
public class XRayGenerationService {

    private static final Logger log = LoggerFactory.getLogger(XRayGenerationService.class);

    private final ProfileSnapshotService snapshotService;
    private final XRayCalculator calculator;
    private final XRayMarkdownRenderer renderer;
    private final XRayHistoryService history;
    private final MatchReviewService reviews;
    private final ObjectMapper objectMapper;
    private final CoachProviders coach;
    private final Clock clock;

    public XRayGenerationService(
            ProfileSnapshotService snapshotService,
            XRayCalculator calculator,
            XRayMarkdownRenderer renderer,
            XRayHistoryService history,
            MatchReviewService reviews,
            ObjectMapper objectMapper,
            CoachProviders coach,
            Clock clock) {
        this.snapshotService = snapshotService;
        this.calculator = calculator;
        this.renderer = renderer;
        this.history = history;
        this.reviews = reviews;
        this.objectMapper = objectMapper;
        this.coach = coach;
        this.clock = clock;
    }

    /** Raio-X salvo, com o que o diagnóstico precisa em seguida. */
    public record Generated(XRayReport report, ProfileXRay xRay, String previousDiagnosis, int replaysRequested) {}

    /** Coleta na OpenDota, calcula, compara com o último diagnóstico e guarda o Raio-X. Não chama a IA. */
    public Generated generate(long accountId, Position position, int parseLimit, Consumer<String> step) {
        step.accept("Coletando suas partidas na OpenDota");
        log.info("Raio-X: coletando dados da conta {} na OpenDota...", accountId);
        ProfileSnapshot snapshot = snapshotService.collect(accountId);
        log.info("Raio-X: {} partida(s) encontrada(s).", snapshot.matches().size());

        int requested = 0;
        if (parseLimit > 0) {
            requested = snapshotService.requestReplayParsing(snapshot.matches(), parseLimit).size();
            if (requested == 0) {
                log.info("Raio-X: nenhuma partida recente precisa de análise de replay.");
            } else {
                log.info("Raio-X: análise de replay pedida para {} partida(s). Rode de novo em uns 15 minutos para"
                        + " ver rotas e itens dessas partidas.", requested);
            }
        }

        step.accept("Calculando o Raio-X");
        ProfileXRay xRay = calculator.calculate(snapshot, position);
        // Evolução e metas medem o que mudou desde o último diagnóstico; sem diagnóstico, desde o último Raio-X.
        CoachDiagnosis previousDiagnosis = history.latestDiagnosis(accountId).orElse(null);
        XRayReport previous = previousDiagnosis != null ? previousDiagnosis.getReport()
                : history.latest(accountId).orElse(null);
        XRayEvolution evolution = evolution(previous, xRay);
        if (evolution != null && previousDiagnosis != null) {
            evolution = evolution.sinceDiagnosis(true);
        }
        List<FocusGoalCheck> goals = previousDiagnosis == null || previousDiagnosis.getId() == null ? List.of()
                : FocusGoalChecker.checkXRay(xRay, history.goals(previousDiagnosis.getId()));
        String markdown = renderer.render(xRay, evolution, goals,
                AreaTrendCalculator.trends(reviews.scores(accountId), null));

        XRayReport report = history.saveReport(new XRayReport(accountId, position, xRay.collectedAt(),
                xRay.recentWindow(), toJson(xRay), markdown));
        log.info("Raio-X: guardado no histórico (Raio-X nº {} desta conta).", history.count(accountId));
        return new Generated(report, xRay, previousDiagnosis == null ? null : previousDiagnosis.getText(), requested);
    }

    /** Pede o diagnóstico à IA (pago) e guarda o texto e as metas dos focos. */
    public CoachDiagnosis diagnose(Generated generated, String providerName, Consumer<String> step) {
        coach.require(providerName);
        step.accept("O coach está escrevendo o diagnóstico");
        log.info("Diagnóstico: gerando com {} (leva cerca de 1 minuto)...", providerName);
        if (generated.previousDiagnosis() != null) {
            log.info("Diagnóstico: o coach vai conferir os focos do diagnóstico anterior.");
        }
        CoachProviders.Generated g = coach.generate(providerName,
                CoachPromptFactory.fromXRayReport(generated.report().getMarkdown(), generated.previousDiagnosis()));
        FocusGoalBlock.Parsed parsed = FocusGoalBlock.parse(g.reply().text());
        CoachDiagnosis diagnosis = history.saveDiagnosis(new CoachDiagnosis(generated.report(), providerName,
                g.reply().model(), clock.instant(), g.reply().inputTokens(), g.reply().outputTokens(), g.cost(),
                parsed.text()));
        saveGoals(diagnosis, generated.xRay(), parsed);
        log.info("Diagnóstico: salvo no histórico (custo estimado US$ {}).", g.cost().toPlainString());
        return diagnosis;
    }

    /** Compara com o Raio-X anterior; sem anterior, ou com um formato antigo que não dá para ler, não compara. */
    private XRayEvolution evolution(XRayReport previous, ProfileXRay current) {
        if (previous == null) {
            log.info("Raio-X: primeiro Raio-X desta conta, sem comparação de evolução.");
            return null;
        }
        try {
            ProfileXRay before = objectMapper.readerFor(ProfileXRay.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(previous.getMetricsJson());
            return XRayEvolutionCalculator.compare(before, current);
        } catch (JsonProcessingException | RuntimeException e) {
            log.warn("Raio-X: não deu para ler o Raio-X anterior ({}); o relatório sai sem a seção de evolução.",
                    e.getMessage());
            return null;
        }
    }

    /** Guarda as metas do bloco da IA, com o valor de partida calculado neste Raio-X. */
    private void saveGoals(CoachDiagnosis diagnosis, ProfileXRay xRay, FocusGoalBlock.Parsed parsed) {
        parsed.ignored().forEach(reason -> log.warn("Diagnóstico: meta ignorada: {}.", reason));
        if (parsed.goals().isEmpty()) {
            log.warn("Diagnóstico: o coach não mandou metas que o app consiga conferir; o próximo Raio-X compara"
                    + " só pelo texto.");
            return;
        }
        List<FocusGoal> goals = new ArrayList<>();
        for (int i = 0; i < parsed.goals().size(); i++) {
            FocusGoalBlock.Draft d = parsed.goals().get(i);
            goals.add(new FocusGoal(diagnosis, i + 1, d.title(), d.metric(), d.heroName(),
                    FocusGoalChecker.xRayValue(xRay, d.metric(), d.heroName()), d.target()));
        }
        history.saveGoals(goals);
        log.info("Diagnóstico: {} meta(s) guardada(s) para conferir no próximo Raio-X e nas partidas.", goals.size());
    }

    private String toJson(ProfileXRay xRay) {
        try {
            return objectMapper.writeValueAsString(xRay);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível converter o Raio-X em JSON", e);
        }
    }
}
