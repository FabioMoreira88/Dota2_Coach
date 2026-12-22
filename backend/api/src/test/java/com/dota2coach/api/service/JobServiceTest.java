package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.api.config.JobProperties;
import com.dota2coach.api.config.PlanoProperties;
import com.dota2coach.api.config.PlanoProperties.Limites;
import com.dota2coach.api.service.JobRejectedException.Reason;
import com.dota2coach.core.enums.JobStatus;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.model.Job;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.repository.AssinaturaRepository;
import com.dota2coach.core.repository.JobRepository;
import com.dota2coach.core.service.PlayerProfileService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Regras dos jobs com o banco de verdade (H2 com as migrações) e a fila rodando na hora. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class JobServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final long MATCH = 9129262678L;
    // 20:00 UTC = 17:00 em São Paulo; o "dia" do limite começa às 03:00 UTC.
    private static final Instant NOW = Instant.parse("2026-12-12T20:00:00Z");

    @Autowired
    private JobRepository jobs;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AssinaturaRepository assinaturas;

    private final PlayerProfileService profiles = mock(PlayerProfileService.class);
    private final XRayGenerationService xRays = mock(XRayGenerationService.class);
    private final MatchAnalysisService matches = mock(MatchAnalysisService.class);
    private final CoachProviders coach = mock(CoachProviders.class);
    private JobService service;

    @BeforeEach
    void setUp() {
        JobProperties props = new JobProperties(2, 3, 5.0, ZoneId.of("America/Sao_Paulo"), null, null, null, null, "gsi");
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        // Pro com teto de US$ 1 para o teste do orçamento; o Grátis fica com os padrões (1 diagnóstico, 5 Raio-X).
        PlanoProperties planoProps = new PlanoProperties(null, new Limites(4, 15, 1.0, 60, true), null, null, null);
        service = new JobService(jobs, profiles, xRays, matches, coach, new AiBudgetService(jdbc, props, clock),
                new PlanoService(assinaturas, planoProps, clock), props, Runnable::run, clock);
        assinaturas.save(new Assinatura(ACCOUNT, Plano.PRO, "manual", NOW.minusSeconds(86_400), null, false));
        when(profiles.position(ACCOUNT)).thenReturn(Optional.of(Position.MID));
        XRayReport report = mock(XRayReport.class);
        when(report.getId()).thenReturn(42L);
        when(xRays.generate(eq(ACCOUNT), any(), anyInt(), any()))
                .thenReturn(new XRayGenerationService.Generated(report, null, null, 0));
    }

    private Job reload(Job job) {
        return jobs.findById(job.getId()).orElseThrow();
    }

    private MatchAnalysisService.Analyzed analyzed(boolean parsed, boolean gsi) {
        return new MatchAnalysisService.Analyzed(mock(MatchReview.class), null, parsed, gsi);
    }

    @Test
    void raioXSemDiagnosticoTerminaComOIdDoRelatorio() {
        Job job = reload(service.startXRay(ACCOUNT, false));

        assertThat(job.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(job.getType()).isEqualTo(JobType.RAIO_X);
        assertThat(job.getPosition()).isEqualTo(Position.MID);
        assertThat(job.getResultId()).isEqualTo(42L);
        assertThat(job.getMessage()).isEqualTo("Raio-X pronto.");
        assertThat(job.isUsesAi()).isFalse();
        verify(xRays, never()).diagnose(any(), any(), any());
        assertThat(service.aiUsage(ACCOUNT).usedToday()).isZero();
    }

    @Test
    void raioXComDiagnosticoChamaOCoachEContaNoLimite() {
        Job job = reload(service.startXRay(ACCOUNT, true));

        assertThat(job.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(job.getMessage()).isEqualTo("Raio-X e diagnóstico prontos.");
        verify(xRays).diagnose(any(), eq("claude"), any());
        assertThat(service.aiUsage(ACCOUNT).usedToday()).isEqualTo(1);
        assertThat(service.aiUsage(ACCOUNT).diagnosesThisMonth()).isEqualTo(1);
        assertThat(service.aiUsage(ACCOUNT).commentsThisMonth()).isZero();
        assertThat(service.aiUsage(ACCOUNT).plano()).isEqualTo(Plano.PRO);
    }

    @Test
    void semPosicaoInformadaNaoComeca() {
        when(profiles.position(ACCOUNT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.startXRay(ACCOUNT, false))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.POSITION_REQUIRED));
        assertThat(jobs.count()).isZero();
    }

    @Test
    void umJobPorContaDeCadaVez() {
        jobs.save(new Job(ACCOUNT, JobType.RAIO_X, null, Position.MID, false, NOW));

        assertThatThrownBy(() -> service.startXRay(ACCOUNT, false))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.ALREADY_RUNNING));
        // Outra conta não é afetada.
        when(profiles.position(1L)).thenReturn(Optional.of(Position.CARRY));
        when(xRays.generate(eq(1L), any(), anyInt(), any())).thenThrow(new IllegalStateException("x"));
        assertThat(service.startXRay(1L, false)).isNotNull();
    }

    @Test
    void limiteDiarioDaIaContaSoHojeESemAsFalhas() {
        Job yesterday = new Job(ACCOUNT, JobType.RAIO_X, null, Position.MID, true,
                Instant.parse("2026-12-12T02:59:00Z"));
        yesterday.done("ok", NOW);
        Job failed = new Job(ACCOUNT, JobType.RAIO_X, null, Position.MID, true, NOW);
        failed.fail("erro", NOW);
        jobs.save(yesterday);
        jobs.save(failed);
        assertThat(service.aiUsage(ACCOUNT).usedToday()).isZero();

        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(true, false));
        service.startXRay(ACCOUNT, true);
        service.startMatch(ACCOUNT, MATCH, null, false);
        service.startMatch(ACCOUNT, MATCH, null, true);

        assertThat(service.aiUsage(ACCOUNT).usedToday()).isEqualTo(2);
        assertThat(service.aiUsage(ACCOUNT).diagnosisRemaining()).isZero();
        // O comentário de partida usa o Sonnet; o diagnóstico, o Opus.
        verify(matches).comment(any(), eq("claude-sonnet"), any());
        assertThatThrownBy(() -> service.startXRay(ACCOUNT, true))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.AI_LIMIT_REACHED));
        // Sem IA continua liberado.
        assertThat(reload(service.startXRay(ACCOUNT, false)).getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void primeiraSemanaDaAssinaturaPagaLiberaMenosEContaDesdeOPagamento() {
        long nova = 777L;
        when(profiles.position(nova)).thenReturn(Optional.of(Position.MID));
        when(xRays.generate(eq(nova), any(), anyInt(), any())).thenReturn(
                new XRayGenerationService.Generated(mock(XRayReport.class), null, null, 0));
        // Usou o diagnóstico do Grátis antes de assinar: não conta na primeira semana do Pro.
        Job antes = new Job(nova, JobType.RAIO_X, null, Position.MID, true, NOW.minusSeconds(7_200));
        antes.done("ok", NOW);
        jobs.save(antes);
        Assinatura paga = new Assinatura(nova, Plano.PRO, "stripe", NOW.minusSeconds(3_600), null, true);
        paga.sincronizar(Plano.PRO, StatusAssinatura.ATIVA, "stripe", "sub_1", "cus_1", "MENSAL",
                NOW.minusSeconds(3_600), NOW.plusSeconds(30L * 86_400), true, null, NOW);
        assinaturas.save(paga);

        JobService.AiUsage uso = service.aiUsage(nova);
        assertThat(uso.diagnosisLimit()).isEqualTo(1);
        assertThat(uso.commentLimit()).isEqualTo(4);
        assertThat(uso.diagnosesThisMonth()).isZero();
        assertThat(uso.firstWeekUntil()).isEqualTo(NOW.minusSeconds(3_600).plusSeconds(7L * 86_400));

        assertThat(reload(service.startXRay(nova, true)).getStatus()).isEqualTo(JobStatus.DONE);
        assertThatThrownBy(() -> service.startXRay(nova, true))
                .isInstanceOfSatisfying(JobRejectedException.class, e -> {
                    assertThat(e.reason()).isEqualTo(Reason.AI_LIMIT_REACHED);
                    assertThat(e.getMessage()).contains("primeira semana do Pro").contains("1 diagnóstico(s)");
                });
        // O Pro dado à mão (setUp) não tem primeira semana.
        assertThat(service.aiUsage(ACCOUNT).firstWeekUntil()).isNull();
        assertThat(service.aiUsage(ACCOUNT).diagnosisLimit()).isEqualTo(4);
    }

    @Test
    void gratisTemUmUsoDoCoachPorMes() {
        long gratis = 555L;
        when(profiles.position(gratis)).thenReturn(Optional.of(Position.MID));
        when(xRays.generate(eq(gratis), any(), anyInt(), any())).thenReturn(
                new XRayGenerationService.Generated(mock(XRayReport.class), null, null, 0));
        Job lastMonth = new Job(gratis, JobType.PARTIDA, MATCH, Position.MID, true,
                Instant.parse("2026-11-30T12:00:00Z"));
        lastMonth.done("ok", NOW);
        jobs.save(lastMonth);

        assertThat(service.aiUsage(gratis).plano()).isEqualTo(Plano.GRATIS);
        assertThat(reload(service.startXRay(gratis, true)).getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(service.aiUsage(gratis).diagnosesThisMonth()).isEqualTo(1);
        assertThatThrownBy(() -> service.startXRay(gratis, true))
                .isInstanceOfSatisfying(JobRejectedException.class, e -> {
                    assertThat(e.reason()).isEqualTo(Reason.AI_LIMIT_REACHED);
                    assertThat(e.getMessage()).contains("1 diagnóstico(s)").contains("plano Grátis")
                            .contains("Assine o Pro");
                });
        assertThat(reload(service.startXRay(gratis, false)).getStatus()).isEqualTo(JobStatus.DONE);
        // O comentário de partida não está no Grátis; a análise sem ele continua liberada.
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(true, false));
        assertThatThrownBy(() -> service.startMatch(gratis, MATCH, null, true))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.getMessage()).contains("não faz parte do plano Grátis"));
        assertThat(reload(service.startMatch(gratis, MATCH, null, false)).getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void proTemQuinzeComentariosEQuatroDiagnosticosPorMes() {
        for (int i = 0; i < 15; i++) {
            Job done = new Job(ACCOUNT, JobType.PARTIDA, MATCH, Position.MID, true, NOW.minusSeconds(86_400L * 2));
            done.done("ok", NOW);
            jobs.save(done);
        }
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(true, false));

        assertThatThrownBy(() -> service.startMatch(ACCOUNT, MATCH, null, true))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.getMessage()).contains("15 comentário de partida(s)"));
        // Os diagnósticos têm limite separado.
        assertThat(service.aiUsage(ACCOUNT).diagnosisRemaining()).isEqualTo(2);
        assertThat(reload(service.startXRay(ACCOUNT, true)).getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void gratisTemCincoRaioXPorMesSemContarAsFalhas() {
        long gratis = 556L;
        when(profiles.position(gratis)).thenReturn(Optional.of(Position.MID));
        for (int i = 0; i < 5; i++) {
            Job done = new Job(gratis, JobType.RAIO_X, null, Position.MID, false, NOW.minusSeconds(3600L * i));
            done.done("ok", NOW);
            jobs.save(done);
        }
        Job failed = new Job(gratis, JobType.RAIO_X, null, Position.MID, false, NOW);
        failed.fail("erro", NOW);
        jobs.save(failed);

        assertThatThrownBy(() -> service.startXRay(gratis, false))
                .isInstanceOfSatisfying(JobRejectedException.class, e -> {
                    assertThat(e.reason()).isEqualTo(Reason.XRAY_LIMIT_REACHED);
                    assertThat(e.getMessage()).contains("5 Raio-X do plano Grátis");
                });
        // A análise de partida não conta como Raio-X.
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(true, false));
        assertThat(reload(service.startMatch(gratis, MATCH, null, false)).getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void tetoGlobalDaIaSomaTodasAsContas() {
        jobs.save(new Job(111L, JobType.RAIO_X, null, Position.MID, true, NOW));
        jobs.save(new Job(222L, JobType.RAIO_X, null, Position.MID, true, NOW));
        Job outra = new Job(333L, JobType.RAIO_X, null, Position.MID, true, NOW);
        outra.done("ok", NOW);
        jobs.save(outra);

        assertThatThrownBy(() -> service.startXRay(ACCOUNT, true))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.AI_UNAVAILABLE));
        assertThat(reload(service.startXRay(ACCOUNT, false)).getStatus()).isEqualTo(JobStatus.DONE);
    }

    @Test
    void orcamentoMensalDaContaEDoApp() {
        jdbc.update("insert into xray_report (account_id, position, collected_at, recent_window, metrics_json, markdown) "
                + "values (?, 'MID', ?, 20, '{}', '')", ACCOUNT, java.sql.Timestamp.from(NOW));
        Long report = jdbc.queryForObject("select max(id) from xray_report", Long.class);
        jdbc.update("insert into coach_diagnosis (report_id, provider, model, generated_at, input_tokens, "
                + "output_tokens, cost_usd, text) values (?, 'claude', 'm', ?, 1, 1, 1.00, '')", report,
                java.sql.Timestamp.from(NOW.minusSeconds(86_400)));

        assertThatThrownBy(() -> service.startXRay(ACCOUNT, true))
                .isInstanceOfSatisfying(JobRejectedException.class, e -> {
                    assertThat(e.reason()).isEqualTo(Reason.AI_LIMIT_REACHED);
                    assertThat(e.getMessage()).contains("deste mês");
                });
        // Outra conta ainda tem orçamento, até o app inteiro chegar no teto do mês.
        when(profiles.position(777L)).thenReturn(Optional.of(Position.MID));
        jdbc.update("update coach_diagnosis set cost_usd = 5.00");
        assertThatThrownBy(() -> service.startXRay(777L, true))
                .isInstanceOfSatisfying(JobRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.AI_UNAVAILABLE));
    }

    @Test
    void iaSemChaveRecusaAntesDeComecar() {
        doThrow(new IllegalStateException("Falta a chave do provedor 'claude' no .env")).when(coach).require("claude");

        assertThatThrownBy(() -> service.startXRay(ACCOUNT, true))
                .isInstanceOfSatisfying(JobRejectedException.class, e -> {
                    assertThat(e.reason()).isEqualTo(Reason.AI_UNAVAILABLE);
                    assertThat(e.getMessage()).doesNotContain(".env");
                });
        assertThat(jobs.count()).isZero();
    }

    @Test
    void falhaDaOpenDotaViraMensagemParaOJogador() {
        when(xRays.generate(eq(ACCOUNT), any(), anyInt(), any()))
                .thenThrow(new ExternalServiceUnavailableException("OpenDota", new RuntimeException("timeout")));

        Job job = reload(service.startXRay(ACCOUNT, true));

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(job.getMessage()).isEqualTo("A OpenDota não respondeu agora. Tente de novo em alguns minutos.");
        assertThat(service.aiUsage(ACCOUNT).usedToday()).as("falha não gasta o limite").isZero();
    }

    @Test
    void partidaUsaAPosicaoInformadaParaElaOuAPrincipal() {
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(true, false));

        Job job = reload(service.startMatch(ACCOUNT, MATCH, Position.SOFT_SUPPORT, false));
        Job other = reload(service.startMatch(ACCOUNT, MATCH, null, false));

        assertThat(job.getPosition()).isEqualTo(Position.SOFT_SUPPORT);
        assertThat(job.getResultId()).isEqualTo(MATCH);
        assertThat(job.getMessage()).isEqualTo("Análise pronta.");
        assertThat(other.getPosition()).isEqualTo(Position.MID);
        verify(matches).analyze(eq(MATCH), eq(ACCOUNT), eq(Position.SOFT_SUPPORT), any(), any());
    }

    @Test
    void partidaSemReplayNemGsiNaoChamaOCoachENaoGastaOLimite() {
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenReturn(analyzed(false, false));

        Job job = reload(service.startMatch(ACCOUNT, MATCH, null, true));

        assertThat(job.getStatus()).isEqualTo(JobStatus.DONE);
        assertThat(job.isUsesAi()).isFalse();
        assertThat(job.getMessage()).contains("sem o comentário do coach").contains("15 minutos");
        verify(matches, never()).comment(any(), any(), any());
        assertThat(service.aiUsage(ACCOUNT).usedToday()).isZero();
    }

    @Test
    void contaQueNaoEstaNaPartidaFalhaComAMensagemDoApp() {
        when(matches.analyze(anyLong(), anyLong(), any(), any(), any())).thenThrow(new IllegalArgumentException(
                "A conta 34839344 não aparece na partida 1 (ou está com os dados públicos desligados)."));

        Job job = reload(service.startMatch(ACCOUNT, 1L, null, true));

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(job.getMessage()).startsWith("A conta 34839344 não aparece na partida 1");
    }

    @Test
    void jobDeOutraContaNaoAparece() {
        Job job = service.startXRay(ACCOUNT, false);

        assertThat(service.find(ACCOUNT, job.getId())).isPresent();
        assertThat(service.find(1L, job.getId())).isEmpty();
        assertThat(service.recent(1L)).isEmpty();
        assertThat(service.recent(ACCOUNT)).hasSize(1);
    }

    @Test
    void jobsInterrompidosPeloReinicioViramFalha() {
        Job queued = jobs.save(new Job(ACCOUNT, JobType.RAIO_X, null, Position.MID, true, NOW));

        service.failInterrupted();

        Job job = reload(queued);
        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(job.getMessage()).contains("reiniciou");
    }
}
