package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import com.dota2coach.api.service.JobRejectedException.Reason;
import com.dota2coach.core.enums.JobStatus;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.exception.PlayerNotFoundException;
import com.dota2coach.core.model.Job;
import com.dota2coach.core.repository.JobRepository;
import com.dota2coach.core.service.PlayerProfileService;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Começa e acompanha o Raio-X e a análise de partida pedidos pelo navegador. Um job por conta de cada vez, e os que
 * chamam a IA paga respeitam o limite diário da conta, conferido antes de começar.
 */
@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);
    private static final Set<JobStatus> ACTIVE = EnumSet.of(JobStatus.QUEUED, JobStatus.RUNNING);

    private final JobRepository jobs;
    private final PlayerProfileService profiles;
    private final XRayGenerationService xRays;
    private final MatchAnalysisService matches;
    private final CoachProviders coach;
    private final AiBudgetService budget;
    private final JobProperties properties;
    private final Executor executor;
    private final Clock clock;

    public JobService(
            JobRepository jobs,
            PlayerProfileService profiles,
            XRayGenerationService xRays,
            MatchAnalysisService matches,
            CoachProviders coach,
            AiBudgetService budget,
            JobProperties properties,
            @Qualifier("jobExecutor") Executor executor,
            Clock clock) {
        this.jobs = jobs;
        this.profiles = profiles;
        this.xRays = xRays;
        this.matches = matches;
        this.coach = coach;
        this.budget = budget;
        this.properties = properties;
        this.executor = executor;
        this.clock = clock;
    }

    /** Uso da IA hoje, no fuso configurado. */
    public record AiUsage(int dailyLimit, long usedToday) {

        public boolean reached() {
            return usedToday >= dailyLimit;
        }
    }

    public AiUsage aiUsage(long accountId) {
        long used = jobs.countByAccountIdAndUsesAiTrueAndStatusNotAndCreatedAtGreaterThanEqual(accountId,
                JobStatus.FAILED, startOfDay());
        return new AiUsage(properties.aiDailyLimit(), used);
    }

    /** Se o app inteiro já usou a IA o máximo de vezes de hoje. */
    boolean globalAiLimitReached() {
        return jobs.countByUsesAiTrueAndStatusNotAndCreatedAtGreaterThanEqual(JobStatus.FAILED, startOfDay())
                >= properties.aiGlobalDailyLimit();
    }

    private Instant startOfDay() {
        return LocalDate.now(clock.withZone(properties.zone())).atStartOfDay(properties.zone()).toInstant();
    }

    /** Começa um Raio-X com a posição informada; com diagnóstico, chama a IA. */
    public Job startXRay(long accountId, boolean diagnose) {
        Position position = requirePosition(accountId);
        Job job = enqueue(accountId, new Job(accountId, JobType.RAIO_X, null, position, diagnose, clock.instant()));
        executor.execute(() -> run(job.getId(), step -> runXRay(job.getId(), accountId, position, diagnose, step)));
        return job;
    }

    /**
     * Começa a análise de uma partida. A posição é a que o jogador mandou para esta partida, ou a posição principal
     * informada; nunca é deduzida.
     */
    public Job startMatch(long accountId, long matchId, Position position, boolean comment) {
        Position used = position != null ? position : requirePosition(accountId);
        Job job = enqueue(accountId, new Job(accountId, JobType.PARTIDA, matchId, used, comment, clock.instant()));
        executor.execute(() -> run(job.getId(), step -> runMatch(job.getId(), accountId, matchId, used, comment,
                step)));
        return job;
    }

    public Optional<Job> find(long accountId, long id) {
        return jobs.findByIdAndAccountId(id, accountId);
    }

    /** Últimos jobs da conta, do mais recente para o mais antigo. */
    public List<Job> recent(long accountId) {
        return jobs.findTop10ByAccountIdOrderByCreatedAtDesc(accountId);
    }

    /** Jobs que estavam rodando quando o servidor parou não voltam sozinhos. */
    @EventListener(ApplicationReadyEvent.class)
    public void failInterrupted() {
        List<Job> interrupted = jobs.findByStatusIn(ACTIVE);
        interrupted.forEach(j -> j.fail("O servidor reiniciou antes de terminar. Comece de novo.", clock.instant()));
        if (!interrupted.isEmpty()) {
            jobs.saveAll(interrupted);
            log.info("Jobs: {} job(s) interrompido(s) pelo reinício marcados como falha.", interrupted.size());
        }
    }

    private Position requirePosition(long accountId) {
        return profiles.position(accountId).orElseThrow(() -> new JobRejectedException(Reason.POSITION_REQUIRED,
                "Informe sua posição principal antes de começar."));
    }

    /** Confere as regras e guarda o job na fila; sincronizado para dois cliques não criarem dois jobs. */
    private synchronized Job enqueue(long accountId, Job job) {
        if (jobs.existsByAccountIdAndStatusIn(accountId, ACTIVE)) {
            throw new JobRejectedException(Reason.ALREADY_RUNNING,
                    "Já tem uma tarefa sua em andamento. Espere ela terminar.");
        }
        if (job.isUsesAi()) {
            AiUsage usage = aiUsage(accountId);
            if (usage.reached()) {
                throw new JobRejectedException(Reason.AI_LIMIT_REACHED, "Você já usou o coach " + usage.usedToday()
                        + " vez(es) hoje, que é o limite diário. Amanhã libera de novo.");
            }
            if (budget.accountBudgetReached(accountId)) {
                throw new JobRejectedException(Reason.AI_LIMIT_REACHED,
                        "Você já usou o coach o máximo deste mês. No dia 1º libera de novo.");
            }
            if (globalAiLimitReached() || budget.globalBudgetReached()) {
                log.warn("Jobs: teto global da IA atingido (diário {} pedidos, mensal US$ {}).",
                        properties.aiGlobalDailyLimit(), properties.aiMonthlyBudgetUsd());
                throw new JobRejectedException(Reason.AI_UNAVAILABLE,
                        "O coach já atendeu o máximo de pedidos de hoje. Tente sem o coach ou amanhã.");
            }
            try {
                coach.require(properties.coachProvider());
            } catch (IllegalStateException e) {
                log.warn("Jobs: IA indisponível: {}", e.getMessage());
                throw new JobRejectedException(Reason.AI_UNAVAILABLE,
                        "O coach está indisponível agora. Tente sem o coach ou mais tarde.");
            }
        }
        return jobs.save(job);
    }

    /** Tarefa do job, que pode atualizar o passo e devolve a mensagem final. */
    private interface Work {
        String run(Consumer<String> step);
    }

    private void run(long jobId, Work work) {
        update(jobId, j -> j.start(clock.instant()));
        try {
            String message = work.run(step -> update(jobId, j -> j.step(step)));
            update(jobId, j -> j.done(message, clock.instant()));
        } catch (RuntimeException e) {
            update(jobId, j -> j.fail(failure(e), clock.instant()));
        }
    }

    private String runXRay(long jobId, long accountId, Position position, boolean diagnose, Consumer<String> step) {
        XRayGenerationService.Generated generated = xRays.generate(accountId, position, properties.parseLimit(),
                step);
        update(jobId, j -> j.result(generated.report().getId()));
        String parses = generated.replaysRequested() == 0 ? ""
                : " Pedimos a análise do replay de " + generated.replaysRequested() + " partida(s); gere de novo em"
                        + " uns 15 minutos para ver rotas e itens delas.";
        if (!diagnose) {
            return "Raio-X pronto." + parses;
        }
        xRays.diagnose(generated, properties.coachProvider(), step);
        return "Raio-X e diagnóstico prontos." + parses;
    }

    private String runMatch(long jobId, long accountId, long matchId, Position position, boolean comment,
            Consumer<String> step) {
        MatchAnalysisService.Analyzed analyzed = matches.analyze(matchId, accountId, position,
                Path.of(properties.gsiDir()), step);
        update(jobId, j -> j.result(matchId));
        String pending = analyzed.replayParsed() ? ""
                : " O replay ainda não foi analisado pela OpenDota; analise de novo em uns 15 minutos para ver rotas,"
                        + " mortes e itens.";
        if (!comment) {
            return "Análise pronta." + pending;
        }
        if (!analyzed.canComment()) {
            update(jobId, Job::skipAi);
            return "Análise pronta, sem o comentário do coach: sem o replay ele teria só o resumo."
                    + " O comentário não contou no seu limite." + pending;
        }
        matches.comment(analyzed, properties.coachProvider(), step);
        return "Análise e comentário do coach prontos." + pending;
    }

    private void update(long jobId, Consumer<Job> change) {
        Job job = jobs.findById(jobId).orElseThrow();
        change.accept(job);
        jobs.save(job);
    }

    /** Mensagem para o jogador; detalhes técnicos ficam só no log. */
    private static String failure(RuntimeException e) {
        if (e instanceof ExternalServiceUnavailableException) {
            log.warn("Jobs: OpenDota indisponível", e);
            return "A OpenDota não respondeu agora. Tente de novo em alguns minutos.";
        }
        if (e instanceof PlayerNotFoundException) {
            return "A OpenDota não encontrou seu perfil. Confira se \"Expor dados públicos de partidas\" está ligado"
                    + " no Dota 2.";
        }
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException) {
            // Mensagens escritas pelo próprio app, em português, para o jogador.
            log.warn("Jobs: {}", e.getMessage());
            return e.getMessage();
        }
        log.error("Jobs: erro inesperado", e);
        return "Algo deu errado. Tente de novo; se continuar, avise.";
    }
}
