package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.metric.XRayCalculator;
import com.dota2coach.api.dto.response.EvolutionResponse;
import com.dota2coach.api.dto.response.EvolutionResponse.MatchScores;
import com.dota2coach.api.dto.response.EvolutionResponse.XRayPoint;
import com.dota2coach.core.enums.FocusMetric;
import com.dota2coach.core.enums.GameMode;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.ScoreArea;
import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.Hero;
import com.dota2coach.core.model.MatchAreaScore;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.MatchReviewComment;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.ProfileSnapshot;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** Séries da evolução a partir do que o Raio-X, o diagnóstico e as análises salvaram (H2 com as migrações). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import({EvolutionService.class, XRayHistoryService.class, MatchReviewService.class, EvolutionServiceTest.Beans.class})
class EvolutionServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final int SNIPER = 35;

    @TestConfiguration
    static class Beans {
        @Bean
        ObjectMapper objectMapper() {
            return JsonMapper.builder().findAndAddModules().build();
        }
    }

    @Autowired
    private EvolutionService evolution;

    @Autowired
    private XRayHistoryService history;

    @Autowired
    private MatchReviewService reviews;

    @Autowired
    private ObjectMapper objectMapper;

    /** Raio-X de 3 partidas de Sniper com {@code wins} vitórias, salvo como o comando salva. */
    private XRayReport xRay(String day, int wins) throws Exception {
        Instant at = Instant.parse(day + "T12:00:00Z");
        List<MatchRecord> matches = IntStream.range(0, 3)
                .mapToObj(i -> new MatchRecord(i + 1, at.minusSeconds(86400L * i), Duration.ofMinutes(40), SNIPER,
                        Side.RADIANT, i < wins, GameMode.ALL_PICK, true, 1, false, 6, 4, 10, 500, 600, 200, 5, 24000,
                        2000, 0, Lane.MID_LANE, List.of(), 0, true))
                .toList();
        PlayerSummary player = new PlayerSummary(SteamId.fromAccountId(ACCOUNT), "Heisenberg", null, 53, null, false, 0, 0,
                List.of());
        var x = new XRayCalculator().calculate(new ProfileSnapshot(player, matches,
                Map.of(SNIPER, new Hero(SNIPER, "Sniper", "agi", List.of())), Map.of(), Map.of(), Map.of(), Map.of(),
                Map.of(), at), Position.MID);
        return history.saveReport(new XRayReport(ACCOUNT, Position.MID, at, 3, objectMapper.writeValueAsString(x),
                "# Raio-X"));
    }

    @Test
    void seriesDosRaioXEMetaComADataEmQueFoiAtingida() throws Exception {
        XRayReport first = xRay("2026-12-01", 1);
        XRayReport second = xRay("2026-12-05", 2);
        xRay("2026-12-09", 1);
        CoachDiagnosis diagnosis = history.saveDiagnosis(new CoachDiagnosis(first, "claude", "claude-opus-5-5",
                Instant.parse("2026-12-01T12:01:00Z"), 1, 1, BigDecimal.ONE, "## Foco"));
        history.saveGoals(List.of(new FocusGoal(diagnosis, 1, "Vencer mais", FocusMetric.WIN_RATE, null, 1 / 3.0,
                0.5)));

        EvolutionResponse e = evolution.evolution(ACCOUNT);

        assertThat(e.xRays()).extracting(XRayPoint::collectedAt).isSorted();
        assertThat(e.xRays()).extracting(XRayPoint::winRate)
                .containsExactly(1 / 3.0, 2 / 3.0, 1 / 3.0);
        assertThat(e.xRays().get(0).goldPerMin()).isEqualTo(500.0);
        assertThat(e.goals()).singleElement().satisfies(g -> {
            assertThat(g.title()).isEqualTo("Vencer mais");
            assertThat(g.reachedAt()).as("atingida no segundo Raio-X").isEqualTo(second.getCollectedAt());
            assertThat(g.current()).as("valor no Raio-X mais recente").isEqualTo(1 / 3.0);
            assertThat(g.status()).isNotEqualTo(FocusGoalCheck.Status.REACHED);
        });
    }

    @Test
    void notasDeCadaPartidaPeloComentarioMaisRecente() {
        MatchReview review = reviews.saveReview(new MatchReview(ACCOUNT, 10L, Position.MID,
                Instant.parse("2026-12-03T12:00:00Z"), true, "{\"heroName\":\"Sniper\",\"won\":true}", "# partida"));
        MatchReviewComment old = reviews.saveComment(new MatchReviewComment(review, "claude", "m",
                Instant.parse("2026-12-03T12:01:00Z"), 1, 1, BigDecimal.ONE, "velho"));
        MatchReviewComment recent = reviews.saveComment(new MatchReviewComment(review, "claude", "m",
                Instant.parse("2026-12-04T12:01:00Z"), 1, 1, BigDecimal.ONE, "novo"));
        reviews.saveScores(List.of(
                new MatchAreaScore(old, ACCOUNT, 10L, old.getGeneratedAt(), ScoreArea.LANE, 3, "x"),
                new MatchAreaScore(recent, ACCOUNT, 10L, recent.getGeneratedAt(), ScoreArea.LANE, 8, "y"),
                new MatchAreaScore(recent, ACCOUNT, 10L, recent.getGeneratedAt(), ScoreArea.VISION, 5, "z")));

        List<MatchScores> scores = evolution.evolution(ACCOUNT).matchScores();

        assertThat(scores).singleElement().satisfies(s -> {
            assertThat(s.matchId()).isEqualTo(10L);
            assertThat(s.lane()).isEqualTo(8);
            assertThat(s.vision()).isEqualTo(5);
            assertThat(s.fights()).isNull();
            assertThat(s.heroName()).isEqualTo("Sniper");
            assertThat(s.won()).isTrue();
            assertThat(s.reasons()).containsEntry(ScoreArea.LANE, "y").containsEntry(ScoreArea.VISION, "z");
        });
    }

    @Test
    void contaSemHistoricoTemSeriesVazias() {
        EvolutionResponse e = evolution.evolution(1L);

        assertThat(e.xRays()).isEmpty();
        assertThat(e.matchScores()).isEmpty();
        assertThat(e.goals()).isEmpty();
    }
}
