package com.dota2coach.api.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.analysis.metric.XRayCalculator;
import com.dota2coach.analysis.report.XRayMarkdownRenderer;
import com.dota2coach.api.config.CoachConfig.CoachClientFactory;
import com.dota2coach.api.config.CoachProperties;
import com.dota2coach.api.config.RaioXProperties;
import com.dota2coach.api.service.CoachProviders;
import com.dota2coach.api.service.XRayGenerationService;
import com.dota2coach.coachai.client.CoachModelClient;
import com.dota2coach.coachai.client.CoachReply;
import com.dota2coach.coachai.enums.ProviderType;
import com.dota2coach.coachai.prompt.CoachPrompt;
import com.dota2coach.collector.service.ProfileSnapshotService;
import com.dota2coach.core.enums.FocusMetric;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.ProfileSnapshot;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;

class RaioXCommandTest {

    private static final long ACCOUNT = 34839344L;

    @TempDir
    Path dir;

    private final ProfileSnapshotService snapshotService = mock(ProfileSnapshotService.class);
    private final XRayHistoryService history = mock(XRayHistoryService.class);
    private final MatchReviewService reviews = mock(MatchReviewService.class);
    private final List<CoachPrompt> prompts = new ArrayList<>();
    private String replyText = "## Foco 1";

    @BeforeEach
    void setUp() {
        when(history.saveReport(any())).thenAnswer(inv -> inv.getArgument(0));
        when(history.saveDiagnosis(any())).thenAnswer(inv -> inv.getArgument(0));
        when(history.count(ACCOUNT)).thenReturn(1L);
    }

    private RaioXCommand command(int parseLimit) {
        return command(parseLimit, false, "chave");
    }

    private RaioXCommand command(int parseLimit, boolean diagnose, String apiKey) {
        RaioXProperties props = new RaioXProperties(
                ACCOUNT, dir.resolve("fase0/raio-x-{accountId}.md").toString(), parseLimit, ZoneId.of("UTC"),
                Position.MID, diagnose, null);
        CoachProperties coach = new CoachProperties(null, null, null, null, Map.of("claude",
                new CoachProperties.Provider(ProviderType.ANTHROPIC, null, apiKey, "claude-opus-5-5", true, true,
                        "high", 4.0, 20.0, null)));
        CoachClientFactory factory = (name, provider) -> new CoachModelClient() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public CoachReply generate(CoachPrompt prompt) {
                prompts.add(prompt);
                return new CoachReply(replyText, "claude-opus-5-5", 5000, 4000, Duration.ofSeconds(40));
            }
        };
        XRayGenerationService generation = new XRayGenerationService(snapshotService, new XRayCalculator(),
                new XRayMarkdownRenderer(props.zone()), history, reviews,
                JsonMapper.builder().findAndAddModules().build(), new CoachProviders(coach, factory),
                Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC));
        return new RaioXCommand(generation, props);
    }

    private static ProfileSnapshot emptySnapshot() {
        PlayerSummary player = new PlayerSummary(
                SteamId.fromAccountId(ACCOUNT), "Heisenberg", null, 53, null, false, 0, 0, List.of());
        return new ProfileSnapshot(player, List.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                Instant.parse("2026-11-11T12:00:00Z"));
    }

    @Test
    void coletaPedeAnaliseESalvaORelatorio() throws Exception {
        ProfileSnapshot snapshot = emptySnapshot();
        when(snapshotService.collect(ACCOUNT)).thenReturn(snapshot);
        when(snapshotService.requestReplayParsing(snapshot.matches(), 5)).thenReturn(List.of(1L, 2L));

        command(5).run(new DefaultApplicationArguments());

        Path report = dir.resolve("fase0/raio-x-34839344.md");
        assertThat(report).exists();
        assertThat(Files.readString(report)).startsWith("# Raio-X de Heisenberg")
                .contains("Meio (posição 2)");
        verify(snapshotService).requestReplayParsing(snapshot.matches(), 5);

        ArgumentCaptor<XRayReport> saved = ArgumentCaptor.forClass(XRayReport.class);
        verify(history).saveReport(saved.capture());
        assertThat(saved.getValue().getAccountId()).isEqualTo(ACCOUNT);
        assertThat(saved.getValue().getPosition()).isEqualTo(Position.MID);
        assertThat(saved.getValue().getMarkdown()).isEqualTo(Files.readString(report));
        assertThat(saved.getValue().getMetricsJson()).contains("\"playerName\":\"Heisenberg\"", "\"mainPosition\":\"MID\"");
        verify(history, never()).saveDiagnosis(any());
        assertThat(prompts).isEmpty();
    }

    @Test
    void comDiagnosticoChamaAIASalvaNoHistoricoEEmArquivo() throws Exception {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());

        command(0, true, "chave").run(new DefaultApplicationArguments());

        assertThat(prompts).hasSize(1);
        assertThat(prompts.get(0).user()).contains("# Raio-X de Heisenberg");
        ArgumentCaptor<CoachDiagnosis> saved = ArgumentCaptor.forClass(CoachDiagnosis.class);
        verify(history).saveDiagnosis(saved.capture());
        assertThat(saved.getValue().getProvider()).isEqualTo("claude");
        assertThat(saved.getValue().getCostUsd()).isEqualByComparingTo("0.1000");
        assertThat(saved.getValue().getText()).isEqualTo("## Foco 1");
        assertThat(Files.readString(dir.resolve("fase0/diagnostico-34839344.md"))).isEqualTo("## Foco 1\n");
    }

    @Test
    void comRaioXAnteriorMostraAEvolucaoEConfereOsFocos() throws Exception {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());
        JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();
        String previousJson = mapper.writeValueAsString(
                new XRayCalculator().calculate(emptySnapshot(), Position.CARRY));
        XRayReport previous = mock(XRayReport.class);
        when(previous.getId()).thenReturn(7L);
        when(previous.getMetricsJson()).thenReturn(previousJson);
        XRayReport newerWithoutDiagnosis = mock(XRayReport.class);
        when(history.latest(ACCOUNT)).thenReturn(Optional.of(newerWithoutDiagnosis));
        when(history.latestDiagnosis(ACCOUNT)).thenReturn(Optional.of(new CoachDiagnosis(previous, "claude", "m",
                Instant.parse("2026-11-01T12:00:00Z"), 1, 1, java.math.BigDecimal.ONE, "Meta: 45 last hits aos 10 min")));

        command(0, true, "chave").run(new DefaultApplicationArguments());

        verify(newerWithoutDiagnosis, org.mockito.Mockito.never()).getMetricsJson();
        assertThat(Files.readString(dir.resolve("fase0/raio-x-34839344.md"))).contains(
                "## Evolução desde o último Raio-X com diagnóstico", "o último que teve diagnóstico do coach",
                "Nenhuma partida nova desde então",
                "A posição informada mudou de Carry (posição 1) para Meio (posição 2)");
        assertThat(prompts.get(0).user()).contains("<diagnostico_anterior>\nMeta: 45 last hits aos 10 min");
    }

    @Test
    void raioXAnteriorIlegivelNaoImpedeONovo() throws Exception {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());
        XRayReport previous = mock(XRayReport.class);
        when(previous.getMetricsJson()).thenReturn("{\"formato\":\"antigo\"}");
        when(history.latest(ACCOUNT)).thenReturn(Optional.of(previous));

        command(0).run(new DefaultApplicationArguments());

        assertThat(Files.readString(dir.resolve("fase0/raio-x-34839344.md"))).doesNotContain("## Evolução");
        verify(history).saveReport(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void metasDoDiagnosticoSaoGuardadasForaDoTexto() throws Exception {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());
        replyText = "## Foco 1\nMeta: 0,5 de vitória.\n\n```metas\n{\"focos\": [{\"titulo\": \"Vencer mais\","
                + " \"metrica\": \"taxa_vitoria\", \"heroi\": null, \"meta\": 0.5}]}\n```\n";

        command(0, true, "chave").run(new DefaultApplicationArguments());

        ArgumentCaptor<CoachDiagnosis> diagnosis = ArgumentCaptor.forClass(CoachDiagnosis.class);
        verify(history).saveDiagnosis(diagnosis.capture());
        assertThat(diagnosis.getValue().getText()).isEqualTo("## Foco 1\nMeta: 0,5 de vitória.");
        assertThat(Files.readString(dir.resolve("fase0/diagnostico-34839344.md")))
                .isEqualTo("## Foco 1\nMeta: 0,5 de vitória.\n");
        ArgumentCaptor<List<FocusGoal>> goals = ArgumentCaptor.forClass(List.class);
        verify(history).saveGoals(goals.capture());
        assertThat(goals.getValue()).singleElement().satisfies(g -> {
            assertThat(g.getOrdinal()).isEqualTo(1);
            assertThat(g.getMetric()).isEqualTo(FocusMetric.WIN_RATE);
            assertThat(g.getTarget()).isEqualTo(0.5);
            assertThat(g.getBaseline()).as("perfil sem partidas não tem valor de partida").isNull();
        });
    }

    @Test
    void metasDoDiagnosticoAnteriorSaoConferidasNoRaioX() throws Exception {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());
        JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();
        XRayReport previous = mock(XRayReport.class);
        when(previous.getId()).thenReturn(7L);
        when(previous.getMetricsJson()).thenReturn(mapper.writeValueAsString(
                new XRayCalculator().calculate(emptySnapshot(), Position.MID)));
        CoachDiagnosis previousDiagnosis = mock(CoachDiagnosis.class);
        when(previousDiagnosis.getId()).thenReturn(9L);
        when(previousDiagnosis.getText()).thenReturn("## Foco 1");
        when(previousDiagnosis.getReport()).thenReturn(previous);
        when(history.latestDiagnosis(ACCOUNT)).thenReturn(Optional.of(previousDiagnosis));
        when(history.goals(9L)).thenReturn(List.of(
                new FocusGoal(previousDiagnosis, 1, "Vencer mais", FocusMetric.WIN_RATE, null, 0.4, 0.5)));

        command(0).run(new DefaultApplicationArguments());

        assertThat(Files.readString(dir.resolve("fase0/raio-x-34839344.md"))).contains(
                "## Metas do último diagnóstico", "| 1. Vencer mais | Taxa de vitória | 40,0% | ≥ 50,0% | — | sem dados |");
    }

    @Test
    void diagnosticoSemChaveFalhaDepoisDeSalvarORaioX() {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());

        assertThatThrownBy(() -> command(0, true, "").run(new DefaultApplicationArguments()))
                .hasMessageContaining("Falta a chave do provedor 'claude'");
        verify(history).saveReport(any());
        assertThat(prompts).isEmpty();
    }

    @Test
    void limiteZeroNaoPedeAnalise() {
        when(snapshotService.collect(ACCOUNT)).thenReturn(emptySnapshot());

        command(0).run(new DefaultApplicationArguments());

        verify(snapshotService, never()).requestReplayParsing(anyList(), anyInt());
    }

    @Test
    void valoresPadraoDasPropriedades() {
        RaioXProperties props = new RaioXProperties(ACCOUNT, null, null, null, null, null, null);

        assertThat(props.resolvedOutput()).isEqualTo("../../docs/fase0/raio-x-34839344.md");
        assertThat(props.parseLimit()).isEqualTo(20);
        assertThat(props.diagnose()).isFalse();
        assertThat(props.coachProvider()).isEqualTo("claude");
        assertThat(props.zone()).isEqualTo(ZoneId.of("America/Sao_Paulo"));
    }
}
