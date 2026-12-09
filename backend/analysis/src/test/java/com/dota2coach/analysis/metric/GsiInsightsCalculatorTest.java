package com.dota2coach.analysis.metric;

import static com.dota2coach.analysis.support.Matches.ACCOUNT;
import static com.dota2coach.analysis.support.Matches.MATCH_ID;
import static com.dota2coach.analysis.support.Matches.sniperMid;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.within;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.FocusGoalCheck.Status;
import com.dota2coach.analysis.evolution.FocusGoalChecker;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiDeath;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiInsights;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiItem;
import com.dota2coach.analysis.report.MatchAnalysisMarkdownRenderer;
import com.dota2coach.analysis.support.Snapshots;
import com.dota2coach.core.enums.FocusMetric;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.GsiTimeline;
import com.dota2coach.core.model.GsiTimeline.Sample;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GsiInsightsCalculatorTest {

    private final MatchAnalysisCalculator calculator = new MatchAnalysisCalculator();

    private static Sample sample(int clock, int gold, int lastHits, boolean alive, int x, int y, List<String> items) {
        return new Sample(clock, gold, 0, lastHits, 0, 0, alive ? 0 : 1, 0, 10, alive, 1000, 1000, 500, 500, x, y,
                1000, 0, alive ? 0 : 40, false, items, List.of(), null);
    }

    /**
     * Sniper (Radiant) de 0 a 12:00. Last hit a cada 10 s até 10:00 e nenhum depois. Ouro sobe 10 por segundo.
     * Power Treads pronta aos 8:00. Morre aos 11:00 na selva inimiga, com 6600 de ouro.
     */
    private static GsiTimeline timeline() {
        List<Sample> samples = new ArrayList<>();
        samples.add(sample(-30, 600, 0, true, -6000, -6000, List.of()));
        for (int t = 0; t <= 720; t++) {
            boolean alive = t < 660 || t > 700;
            int lastHits = Math.min(t, 600) / 10;
            List<String> items = t >= 480 ? List.of("power_treads") : List.of("boots");
            samples.add(sample(t, 600 + 10 * t, lastHits, alive, 3000, -1500, items));
        }
        return new GsiTimeline(MATCH_ID, Snapshots.SNIPER, Side.RADIANT, false, samples);
    }

    @Test
    void ouroParadoMortesMinutosSemFarmEItens() {
        GsiInsights g = calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null, timeline()).gsi();

        assertThat(g.phases()).extracting(MatchAnalysis.GsiPhase::label).containsExactly("0 a 10 min", "10 a 20 min");
        assertThat(g.phases().get(0).lastHitsPerMinute()).isCloseTo(6.0, within(0.01));
        assertThat(g.phases().get(1).maxGold()).isEqualTo(600 + 7200);
        assertThat(g.secondsDead()).isEqualTo(41);
        assertThat(g.secondsUnspent()).as("ouro de 2000 ou mais a partir de 2:20, vivo")
                .isEqualTo(721 - 140 - 41);
        assertThat(g.deaths()).containsExactly(new GsiDeath(660, "selva inimiga", 600 + 6590, true, 1000, 40, false));
        assertThat(g.minutesWithoutLastHit()).as("10:00 a 11:00 sem last hit; o minuto seguinte tem a morte").isEqualTo(1);
        assertThat(g.items()).as("a bota já estava no início; Power Treads é item principal")
                .contains(new GsiItem("Power Treads", 480));
        assertThat(g.lastHitsAt10()).isEqualTo(60);
        assertThat(g.deniesAt10()).isZero();
        assertThat(g.wholeMatch()).as("a gravação para aos 12:00 de uma partida de 40 min").isFalse();
    }

    /** A mesma partida gravada até o fim (40 min), vivo depois da morte aos 11:00. */
    private static GsiTimeline wholeTimeline() {
        List<Sample> samples = new ArrayList<>(timeline().samples());
        for (int t = 721; t <= 2400; t += 10) {
            samples.add(sample(t, 1000, 60, true, 3000, -1500, List.of("power_treads")));
        }
        return new GsiTimeline(MATCH_ID, Snapshots.SNIPER, Side.RADIANT, false, samples);
    }

    @Test
    void semReplayOsFocosUsamAGravacao() {
        MatchAnalysis partial = calculator.analyze(sniperMid(false), ACCOUNT, Position.MID, null, timeline());
        MatchAnalysis whole = calculator.analyze(sniperMid(false), ACCOUNT, Position.MID, null, wholeTimeline());
        List<FocusGoal> goals = List.of(
                new FocusGoal(null, 1, "Rota", FocusMetric.LAST_HITS_AT_10, null, 40.0, 50),
                new FocusGoal(null, 2, "Mortes", FocusMetric.DEATHS_10_20, null, 2.0, 1),
                new FocusGoal(null, 3, "Tempo morto", FocusMetric.SECONDS_DEAD, null, 120.0, 60));

        assertThat(FocusGoalChecker.checkMatch(whole, goals)).extracting(FocusGoalCheck::current,
                FocusGoalCheck::status).containsExactly(
                        tuple(60.0, Status.REACHED), tuple(1.0, Status.REACHED), tuple(41.0, Status.REACHED));
        assertThat(FocusGoalChecker.checkMatch(partial, goals))
                .as("gravação incompleta: mortes e tempo morto ficam sem dados").extracting(FocusGoalCheck::status)
                .containsExactly(Status.REACHED, Status.NO_DATA, Status.NO_DATA);

        String md = new MatchAnalysisMarkdownRenderer(ZoneId.of("UTC"))
                .render(whole, FocusGoalChecker.checkMatch(whole, goals));
        assertThat(md).contains("vêm da sua gravação do GSI", "| 1. Rota | Last hits aos 10 min | ≥ 50,0 | 60,0 |",
                "Farm, mortes e itens aparecem pela sua gravação acima");
    }

    @Test
    void comReplayOsFocosNaoDizemQueVieramDaGravacao() {
        MatchAnalysis parsed = calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null, wholeTimeline());
        List<FocusGoal> goals = List.of(new FocusGoal(null, 1, "Mortes", FocusMetric.DEATHS_10_20, null, 2.0, 1));

        assertThat(new MatchAnalysisMarkdownRenderer(ZoneId.of("UTC"))
                .render(parsed, FocusGoalChecker.checkMatch(parsed, goals))).doesNotContain("vêm da sua gravação");
    }

    @Test
    void gravacaoDeOutraPartidaOuOutroHeroiFicaDeFora() {
        GsiTimeline t = timeline();
        GsiTimeline otherHero = new GsiTimeline(t.matchId(), Snapshots.OGRE, t.side(), t.won(), t.samples());
        GsiTimeline otherMatch = new GsiTimeline(1L, t.heroId(), t.side(), t.won(), t.samples());

        assertThat(calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null, otherHero).gsi()).isNull();
        assertThat(calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null, otherMatch).gsi()).isNull();
        assertThat(calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null).gsi()).isNull();
    }

    @Test
    void regioesDoMapa() {
        assertThat(GsiInsightsCalculator.region(-6500, -6000, Side.RADIANT)).isEqualTo("sua base");
        assertThat(GsiInsightsCalculator.region(-6500, -6000, Side.DIRE)).isEqualTo("base inimiga");
        assertThat(GsiInsightsCalculator.region(200, -100, Side.RADIANT)).isEqualTo("rota do meio");
        assertThat(GsiInsightsCalculator.region(-6200, 2000, Side.DIRE)).isEqualTo("rota de cima");
        assertThat(GsiInsightsCalculator.region(3000, -6200, Side.DIRE)).isEqualTo("rota de baixo");
        assertThat(GsiInsightsCalculator.region(-2500, 2000, Side.RADIANT)).isEqualTo("rio");
        assertThat(GsiInsightsCalculator.region(-747, -4153, Side.DIRE)).isEqualTo("selva inimiga");
    }

    @Test
    void relatorioMostraAGravacaoMesmoSemReplay() {
        String md = new MatchAnalysisMarkdownRenderer(ZoneId.of("UTC"))
                .render(calculator.analyze(sniperMid(false), ACCOUNT, Position.MID, null, timeline()));

        assertThat(md).contains("## Da sua gravação (GSI)",
                "| 0 a 10 min |",
                "| 11:00 | selva inimiga | 7190 | disponível (1000) | 40 s | não |",
                "| Power Treads | 8:00 |",
                "Minutos inteiros, a partir do 10º, vivo e sem nenhum last hit: 1.");
        assertThat(md.indexOf("## Da sua gravação (GSI)")).isLessThan(md.indexOf("## Replay ainda não analisado"));
    }
}
