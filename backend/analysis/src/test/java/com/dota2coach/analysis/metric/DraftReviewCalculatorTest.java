package com.dota2coach.analysis.metric;

import static com.dota2coach.analysis.support.Matches.ACCOUNT;
import static com.dota2coach.analysis.support.Matches.sniperMid;
import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.analysis.metric.MatchAnalysis.DraftFit;
import com.dota2coach.analysis.metric.MatchAnalysis.DraftReview;
import com.dota2coach.analysis.report.MatchAnalysisMarkdownRenderer;
import com.dota2coach.analysis.support.Snapshots;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.HeroMatchups;
import com.dota2coach.core.model.MatchSnapshot;
import java.time.ZoneId;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DraftReviewCalculatorTest {

    private final MatchAnalysisCalculator calculator = new MatchAnalysisCalculator();

    /** Partida do Sniper contra o Axe (47%), com o Ogre Magi do pool indo a 55% contra o Axe. */
    private static MatchSnapshot withPool() {
        MatchSnapshot s = sniperMid(true);
        return new MatchSnapshot(s.match(), s.heroes(), s.items(), s.damageTypes(), s.heroDurations(),
                s.playerMatchups(), s.itemPopularity(), s.itemTimings(), s.abilityNames(),
                Map.of(Snapshots.OGRE, new HeroMatchups(Snapshots.OGRE,
                                Map.of(Snapshots.AXE, new HeroMatchups.Record(500, 275))),
                        99, new HeroMatchups(99, Map.of(Snapshots.AXE, new HeroMatchups.Record(10, 9)))));
    }

    @Test
    void seuPickContraAlternativasDoPoolEPontosFracos() {
        DraftReview r = calculator.analyze(withPool(), ACCOUNT, Position.MID,
                MatchAnalysisCalculatorTestSupport.latestXRay()).draftReview();

        assertThat(r.enemiesPickedBefore()).as("o Axe foi o 1º pick").isEqualTo(1);
        assertThat(r.yourPick()).isEqualTo(new DraftFit("Sniper", 0.47, 1, 0.47, 1, new WinLoss(3, 3), 0.54));
        assertThat(r.alternatives()).as("herói com poucas partidas no confronto fica de fora")
                .containsExactly(new DraftFit("Ogre Magi", 0.55, 1, 0.55, 1, null, null));
        assertThat(r.betterInPool()).isTrue();
        assertThat(r.yourTeamGaps()).containsExactly("nenhum herói com a função Iniciador",
                "só 1 herói com a função Controle", "nenhum herói com a função Resistente (linha de frente)");
        assertThat(r.enemyTeamGaps()).containsExactly("nenhum herói com a função Controle");
    }

    @Test
    void semRaioXNemPoolSoMostraOSeuPick() {
        DraftReview r = calculator.analyze(sniperMid(true), ACCOUNT, Position.MID, null).draftReview();

        assertThat(r.alternatives()).isEmpty();
        assertThat(r.betterInPool()).isFalse();
        assertThat(r.yourPick().yourRecent()).isNull();
    }

    @Test
    void relatorioMostraARevisaoDoDraft() {
        String md = new MatchAnalysisMarkdownRenderer(ZoneId.of("UTC")).render(calculator.analyze(withPool(),
                ACCOUNT, Position.MID, MatchAnalysisCalculatorTestSupport.latestXRay()));

        assertThat(md).contains("### Revisão do draft",
                "não para usar durante um",
                "Quando você escolheu, 1 adversário já estava escolhido",
                "| **Sniper (seu pick)** | 47,0% (1 de 5) | 47,0% (1) | 3 | 100,0% | 54,0% |",
                "| Ogre Magi | 55,0% (1 de 5) | 55,0% (1) | – | – | – |",
                "Pelos confrontos, Ogre Magi encaixava melhor que o Sniper contra estes adversários.",
                "- Time adversário: nenhum herói com a função Controle.");
        assertThat(md.indexOf("### Revisão do draft")).isLessThan(md.indexOf("### Força dos times"));
    }
}
