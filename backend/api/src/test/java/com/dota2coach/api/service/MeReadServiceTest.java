package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.metric.XRayCalculator;
import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.PainelResponse;
import com.dota2coach.api.dto.response.XRayDetailResponse;
import com.dota2coach.core.enums.FocusMetric;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.ScoreArea;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.MatchAreaScore;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.MatchReviewComment;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.ProfileSnapshot;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.PlayerProfileService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** Lê do banco (H2 com as migrações) o que o Raio-X e a análise de partida salvaram. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import({MeReadService.class, XRayHistoryService.class, MatchReviewService.class, PlayerProfileService.class,
        MeReadServiceTest.Beans.class})
class MeReadServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final long OTHER = 1L;

    @TestConfiguration
    static class Beans {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-12T20:00:00Z"), ZoneOffset.UTC);
        }

        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().findAndAddModules().build();
        }
    }

    @Autowired
    private MeReadService read;

    @Autowired
    private XRayHistoryService history;

    @Autowired
    private MatchReviewService reviews;

    @Autowired
    private PlayerProfileService profiles;

    @Autowired
    private ObjectMapper objectMapper;

    private XRayReport diagnosed;
    private XRayReport latest;

    private String xRayJson() throws Exception {
        PlayerSummary player = new PlayerSummary(SteamId.fromAccountId(ACCOUNT), "Heisenberg", null, 53, null, false, 0, 0,
                List.of());
        return objectMapper.writeValueAsString(new XRayCalculator().calculate(new ProfileSnapshot(player, List.of(),
                Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Instant.parse("2026-12-01T12:00:00Z")),
                Position.MID));
    }

    @BeforeEach
    void salvaHistorico() throws Exception {
        String json = xRayJson();
        diagnosed = history.saveReport(new XRayReport(ACCOUNT, Position.MID, Instant.parse("2026-12-01T12:00:00Z"),
                20, json, "# Raio-X 1"));
        latest = history.saveReport(new XRayReport(ACCOUNT, Position.MID, Instant.parse("2026-12-05T12:00:00Z"), 20,
                json, "# Raio-X 2"));
        history.saveReport(new XRayReport(OTHER, null, Instant.parse("2026-12-06T12:00:00Z"), 20, json, "# outro"));
        CoachDiagnosis diagnosis = history.saveDiagnosis(new CoachDiagnosis(diagnosed, "claude", "claude-opus-5-5",
                Instant.parse("2026-12-01T12:01:00Z"), 1, 1, BigDecimal.ONE, "## Foco 1"));
        history.saveGoals(List.of(new FocusGoal(diagnosis, 1, "Vencer mais", FocusMetric.WIN_RATE, null, 0.4, 0.5)));

        String match = "{\"heroName\":\"Ogre Magi\",\"won\":true}";
        reviews.saveReview(new MatchReview(ACCOUNT, 10L, Position.MID, Instant.parse("2026-12-02T12:00:00Z"), false,
                match, "# sem replay"));
        MatchReview withReplay = reviews.saveReview(new MatchReview(ACCOUNT, 10L, Position.MID,
                Instant.parse("2026-12-03T12:00:00Z"), true, match, "# com replay"));
        MatchReviewComment comment = reviews.saveComment(new MatchReviewComment(withReplay, "claude",
                "claude-opus-5-5", Instant.parse("2026-12-03T12:02:00Z"), 1, 1, BigDecimal.ONE, "## Lição 1"));
        reviews.saveScores(List.of(new MatchAreaScore(comment, ACCOUNT, 10L, comment.getGeneratedAt(), ScoreArea.LANE,
                9, "49 LH")));
        reviews.saveReview(new MatchReview(ACCOUNT, 11L, Position.MID, Instant.parse("2026-12-04T12:00:00Z"), true,
                "{}", "# outra"));
        profiles.changePosition(ACCOUNT, Position.MID);
    }

    @Test
    void painelUsaOUltimoDiagnosticoEAsPartidasMaisRecentes() {
        PainelResponse painel = read.painel(ACCOUNT);

        assertThat(painel.position()).isEqualTo(Position.MID);
        assertThat(painel.latestXRay().id()).isEqualTo(latest.getId());
        assertThat(painel.latestXRay().diagnosed()).isFalse();
        assertThat(painel.diagnosedAt()).isEqualTo(Instant.parse("2026-12-01T12:01:00Z"));
        assertThat(painel.goals()).extracting(FocusGoalCheck::title).containsExactly("Vencer mais");
        assertThat(painel.areaTrends()).singleElement().satisfies(t -> assertThat(t.area()).isEqualTo(ScoreArea.LANE));
        assertThat(painel.recentReviews()).extracting(MatchReviewSummaryResponse::matchId).containsExactly(11L, 10L);
        assertThat(painel.recentReviews().get(1)).satisfies(r -> {
            assertThat(r.heroName()).isEqualTo("Ogre Magi");
            assertThat(r.won()).isTrue();
            assertThat(r.replayParsed()).as("a análise mais recente da partida").isTrue();
            assertThat(r.commented()).isTrue();
        });
    }

    @Test
    void destaquesDaListaVemDoJsonSalvo() throws Exception {
        var metrics = new ObjectMapper().readTree("""
                {"rankTier": 45, "overview": {"recent": {"games": 20, "wins": 11}},
                 "fundamentals": {"latest": {"matches": 20, "kda": 3.4, "goldPerMin": 512.5}},
                 "heroes": [{"heroId": 1, "recent": {"games": 2}}, {"heroId": 74, "recent": {"games": 8}},
                            {"name": "sem id", "recent": {"games": 9}}, {"heroId": 5, "recent": {"games": 4}},
                            {"heroId": 9, "recent": {"games": 1}}]}
                """);
        var h = MeReadService.highlights(metrics);
        assertThat(h.rankTier()).isEqualTo(45);
        assertThat(h.games()).isEqualTo(20);
        assertThat(h.wins()).isEqualTo(11);
        assertThat(h.kda()).isEqualTo(3.4);
        assertThat(h.goldPerMin()).isEqualTo(512.5);
        assertThat(h.topHeroIds()).containsExactly(74, 5, 1);
        assertThat(MeReadService.highlights(new ObjectMapper().createObjectNode())).isNull();
    }

    @Test
    void raioXSoDaPropriaConta() {
        assertThat(read.xRays(ACCOUNT)).hasSize(2);

        XRayDetailResponse detail = read.xRay(ACCOUNT, diagnosed.getId()).orElseThrow();
        assertThat(detail.summary().diagnosed()).isTrue();
        assertThat(detail.markdown()).isEqualTo("# Raio-X 1");
        assertThat(detail.metrics().path("collectedAt").isMissingNode()).isFalse();
        assertThat(detail.diagnosis().text()).isEqualTo("## Foco 1");
        assertThat(detail.diagnosis().goals()).singleElement().satisfies(g -> {
            assertThat(g.metricLabel()).isEqualTo("Taxa de vitória");
            assertThat(g.target()).isEqualTo(0.5);
        });

        assertThat(detail.evolution()).as("primeiro Raio-X da conta").isNull();
        assertThat(detail.previousGoals()).isEmpty();

        Long otherId = history.history(OTHER).get(0).getId();
        assertThat(read.xRay(ACCOUNT, otherId)).isEmpty();
    }

    @Test
    void raioXSeguinteComparaComODiagnosticoAnteriorEConfereAsMetas() {
        XRayDetailResponse detail = read.xRay(ACCOUNT, latest.getId()).orElseThrow();

        assertThat(detail.diagnosis()).isNull();
        assertThat(detail.evolution()).isNotNull();
        assertThat(detail.evolution().sinceDiagnosis()).isTrue();
        assertThat(detail.evolution().previousAt()).isEqualTo(Instant.parse("2026-12-01T12:00:00Z"));
        assertThat(detail.previousGoals()).singleElement().satisfies(g -> {
            assertThat(g.title()).isEqualTo("Vencer mais");
            assertThat(g.baseline()).isEqualTo(0.4);
        });
    }

    @Test
    void analiseDaPartidaComComentarioENotas() {
        var detail = read.matchReview(ACCOUNT, 10L).orElseThrow();

        assertThat(detail.markdown()).isEqualTo("# com replay");
        assertThat(detail.comment().text()).isEqualTo("## Lição 1");
        assertThat(detail.comment().scores()).singleElement().satisfies(s -> {
            assertThat(s.area()).isEqualTo(ScoreArea.LANE);
            assertThat(s.score()).isEqualTo(9);
        });
        assertThat(read.matchReview(ACCOUNT, 11L).orElseThrow().comment()).isNull();
        assertThat(read.matchReview(OTHER, 10L)).isEmpty();
    }

    @Test
    void contaNovaTemPainelVazio() {
        PainelResponse painel = read.painel(999L);

        assertThat(painel.position()).isNull();
        assertThat(painel.latestXRay()).isNull();
        assertThat(painel.goals()).isEmpty();
        assertThat(painel.recentReviews()).isEmpty();
    }
}
