package com.dota2coach.api.service;

import com.dota2coach.analysis.evolution.AreaTrend;
import com.dota2coach.analysis.evolution.AreaTrendCalculator;
import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.FocusGoalChecker;
import com.dota2coach.analysis.metric.MatchAnalysis;
import com.dota2coach.analysis.metric.MatchAnalysisCalculator;
import com.dota2coach.analysis.metric.ProfileXRay;
import com.dota2coach.analysis.report.MatchAnalysisMarkdownRenderer;
import com.dota2coach.coachai.prompt.AreaScoreTable;
import com.dota2coach.coachai.prompt.CoachPromptFactory;
import com.dota2coach.collector.gsi.GsiRecordingReader;
import com.dota2coach.collector.service.MatchDataService;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.GsiTimeline;
import com.dota2coach.core.model.MatchAreaScore;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.MatchReviewComment;
import com.dota2coach.core.model.MatchSnapshot;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Analisa uma partida, compara com o último Raio-X e guarda a análise; se pedido, o coach comenta. Usado pelo
 * comando de linha de comando e pelos jobs que o navegador começa.
 */
@Service
public class MatchAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(MatchAnalysisService.class);

    /** Partidas recentes com um herói para ele contar como parte do pool na revisão do draft. */
    static final int POOL_GAMES = 3;

    private final MatchDataService matchDataService;
    private final MatchAnalysisCalculator calculator;
    private final MatchAnalysisMarkdownRenderer renderer;
    private final XRayHistoryService history;
    private final MatchReviewService reviews;
    private final ObjectMapper objectMapper;
    private final CoachProviders coach;
    private final Clock clock;

    public MatchAnalysisService(
            MatchDataService matchDataService,
            MatchAnalysisCalculator calculator,
            MatchAnalysisMarkdownRenderer renderer,
            XRayHistoryService history,
            MatchReviewService reviews,
            ObjectMapper objectMapper,
            CoachProviders coach,
            Clock clock) {
        this.matchDataService = matchDataService;
        this.calculator = calculator;
        this.renderer = renderer;
        this.history = history;
        this.reviews = reviews;
        this.objectMapper = objectMapper;
        this.coach = coach;
        this.clock = clock;
    }

    /** Análise salva, com o que o comentário precisa em seguida. */
    public record Analyzed(MatchReview review, CoachDiagnosis currentDiagnosis, boolean replayParsed, boolean hasGsi) {

        /** Sem replay analisado e sem gravação do GSI o coach teria só o resumo, então não comenta. */
        public boolean canComment() {
            return replayParsed || hasGsi;
        }
    }

    /** Busca a partida na OpenDota, analisa e guarda. Não chama a IA. */
    public Analyzed analyze(long matchId, long accountId, Position position, Path gsiDir, Consumer<String> step) {
        XRayReport latestReport = history.latest(accountId).orElse(null);
        ProfileXRay latestXRay = xRayOf(latestReport);
        step.accept("Buscando a partida na OpenDota");
        log.info("Partida: buscando a partida {} na OpenDota...", matchId);
        MatchSnapshot snapshot = matchDataService.collect(matchId, accountId, poolHeroes(latestXRay, position))
                .orElseThrow(() -> new IllegalStateException(
                        "A OpenDota ainda não tem o resultado da partida " + matchId + ". Confira o id."));
        if (!snapshot.match().replayParsed()) {
            requestParse(matchId);
        }

        step.accept("Analisando a partida");
        MatchAnalysis analysis = calculator.analyze(snapshot, accountId, position, latestXRay,
                gsiTimeline(gsiDir, accountId, matchId));
        // Os focos atuais são os do último diagnóstico, mesmo que haja um Raio-X mais novo sem diagnóstico.
        CoachDiagnosis currentDiagnosis = history.latestDiagnosis(accountId).orElse(null);
        List<FocusGoalCheck> goals = currentDiagnosis == null || currentDiagnosis.getId() == null ? List.of()
                : FocusGoalChecker.checkMatch(analysis, history.goals(currentDiagnosis.getId()));
        List<AreaTrend> areaTrends = AreaTrendCalculator.trends(reviews.scores(accountId), matchId);
        String markdown = renderer.render(analysis, goals, areaTrends);

        MatchReview review = reviews.saveReview(new MatchReview(accountId, matchId, position, clock.instant(),
                analysis.replayParsed(), toJson(analysis), markdown));
        log.info("Partida: guardada no histórico de análises da conta.");
        return new Analyzed(review, currentDiagnosis, analysis.replayParsed(), analysis.gsi() != null);
    }

    /** O coach comenta a partida (pago) e as notas por área vão para a tendência. */
    public MatchReviewComment comment(Analyzed analyzed, String providerName, Consumer<String> step) {
        coach.require(providerName);
        if (!analyzed.replayParsed()) {
            log.info("Partida: o replay ainda não foi analisado; o coach comenta com a sua gravação do GSI."
                    + " Rode de novo com o replay pronto para a revisão completa.");
        }
        step.accept("O coach está comentando a partida");
        String currentFocus = analyzed.currentDiagnosis() == null ? null : analyzed.currentDiagnosis().getText();
        log.info("Partida: o coach está comentando com {} (leva cerca de 1 minuto)...", providerName);
        MatchReview review = analyzed.review();
        CoachProviders.Generated g = coach.generate(providerName,
                CoachPromptFactory.fromMatchAnalysis(review.getMarkdown(), currentFocus));
        MatchReviewComment comment = reviews.saveComment(new MatchReviewComment(review, providerName,
                g.reply().model(), clock.instant(), g.reply().inputTokens(), g.reply().outputTokens(), g.cost(),
                g.reply().text()));
        saveScores(review, comment);
        log.info("Partida: comentário do coach salvo no histórico (custo estimado US$ {}).",
                g.cost().toPlainString());
        return comment;
    }

    /** Guarda as notas da tabela "Notas por área" para a tendência das próximas revisões e do Raio-X. */
    private void saveScores(MatchReview review, MatchReviewComment comment) {
        List<AreaScoreTable.Row> rows = AreaScoreTable.parse(comment.getText());
        if (rows.isEmpty()) {
            log.warn("Partida: o comentário veio sem a tabela de notas por área; esta partida fica fora da tendência.");
            return;
        }
        reviews.saveScores(rows.stream().map(r -> new MatchAreaScore(comment, review.getAccountId(),
                review.getMatchId(), comment.getGeneratedAt(), r.area(), r.score(), r.reason())).toList());
        log.info("Partida: {} nota(s) por área guardada(s) para acompanhar sua evolução.", rows.size());
    }

    private String toJson(MatchAnalysis analysis) {
        try {
            return objectMapper.writeValueAsString(analysis);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível converter a análise da partida em JSON", e);
        }
    }

    private void requestParse(long matchId) {
        try {
            matchDataService.requestReplayParsing(matchId);
            log.info("Partida: o replay ainda não foi analisado pela OpenDota. Análise pedida; rode de novo em uns"
                    + " 15 minutos para ver rotas, mortes e itens.");
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Partida: o replay ainda não foi analisado e não foi possível pedir a análise: {}",
                    e.getMessage());
        }
    }

    /** Gravação do GSI desta partida, se existir na pasta das gravações (a enviada pelo app ou a local). */
    private GsiTimeline gsiTimeline(Path gsiDir, long accountId, long matchId) {
        Path file = GsiRecordingsService.recordingFile(gsiDir, accountId, matchId);
        try {
            GsiTimeline timeline = new GsiRecordingReader(objectMapper).read(file).orElse(null);
            if (timeline != null) {
                log.info("Partida: usando a gravação do GSI em {}.", file);
            }
            return timeline;
        } catch (IOException | UncheckedIOException e) {
            log.warn("Partida: não foi possível ler a gravação do GSI ({}); seguindo sem ela.", e.getMessage());
            return null;
        }
    }

    /**
     * Heróis do pool recente (3 partidas ou mais no último Raio-X) que contam para a posição informada, para a
     * revisão do draft. Nas posições 1 a 3 fica de fora o herói que o jogador costuma jogar em outra rota.
     */
    static List<Integer> poolHeroes(ProfileXRay xRay, Position position) {
        if (xRay == null) {
            return List.of();
        }
        return xRay.heroes().stream()
                .filter(h -> h.recent().games() >= POOL_GAMES)
                .filter(h -> h.playedIn(position))
                .map(ProfileXRay.HeroLine::heroId)
                .toList();
    }

    /** Números do último Raio-X salvo da conta, para comparar a partida com o padrão do jogador. */
    private ProfileXRay xRayOf(XRayReport report) {
        if (report == null) {
            log.info("Partida: ainda não há Raio-X salvo desta conta; a partida não será comparada com o seu padrão.");
            return null;
        }
        try {
            return objectMapper.readValue(report.getMetricsJson(), ProfileXRay.class);
        } catch (JsonProcessingException e) {
            log.warn("Partida: não foi possível ler o último Raio-X salvo ({}); seguindo sem comparar com o seu"
                    + " padrão.", e.getOriginalMessage());
            return null;
        }
    }
}
