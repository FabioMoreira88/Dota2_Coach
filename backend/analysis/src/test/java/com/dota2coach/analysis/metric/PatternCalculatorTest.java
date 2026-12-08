package com.dota2coach.analysis.metric;

import static com.dota2coach.analysis.support.Snapshots.SNIPER;
import static com.dota2coach.analysis.support.Snapshots.match;
import static com.dota2coach.analysis.support.Snapshots.snapshot;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.dota2coach.analysis.metric.ProfileXRay.PatternBucket;
import com.dota2coach.analysis.metric.ProfileXRay.Patterns;
import com.dota2coach.analysis.report.XRayMarkdownRenderer;
import com.dota2coach.core.model.HeroVersus;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.ProfileSnapshot;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PatternCalculatorTest {

    /**
     * Sessão 1 (há 10 dias, partidas de 40 min com 17 min de intervalo): derrota, vitória, derrota.
     * Sessão 2 (há 5 dias): vitória. Todas começam à tarde em UTC.
     */
    private static ProfileSnapshot withVersus() {
        List<MatchRecord> matches = List.of(
                match(4, SNIPER, true, 5), match(3, SNIPER, false, 9.92), match(2, SNIPER, true, 9.96),
                match(1, SNIPER, false, 10));
        ProfileSnapshot base = snapshot(53, matches);
        return new ProfileSnapshot(base.player(), base.matches(), base.heroes(), base.items(), base.heroMeta(),
                base.itemPopularity(), base.benchmarks(), base.matchDetails(), base.collectedAt(),
                Map.of(84, new HeroVersus(84, 6, 1, 2, 1), SNIPER, new HeroVersus(SNIPER, 0, 0, 4, 2)));
    }

    @Test
    void sessaoSequenciaDuracaoHorarioEAdversarios() {
        Patterns p = new XRayCalculator(ZoneOffset.UTC).calculate(withVersus()).patterns();

        assertThat(p.matches()).isEqualTo(4);
        assertThat(p.afterLoss()).isEqualTo(new WinLoss(1, 1));
        assertThat(p.afterWin()).isEqualTo(new WinLoss(1, 0));
        assertThat(p.bySessionGame()).extracting(PatternBucket::label, b -> b.result().games(),
                b -> b.result().wins()).containsExactly(
                        tuple("1ª partida da sessão", 2, 1), tuple("2ª partida", 1, 1), tuple("3ª partida", 1, 0),
                        tuple("4ª partida ou mais", 0, 0));
        assertThat(p.byDuration()).extracting(b -> b.result().games()).containsExactly(0, 0, 4, 0);
        assertThat(p.byPeriod()).extracting(b -> b.result().games()).containsExactly(0, 0, 4, 0);
        assertThat(p.versus()).as("só heróis enfrentados")
                .containsExactly(new ProfileXRay.VersusLine(84, "Ogre Magi", 6, 1));
    }

    @Test
    void relatorioMostraOsPadroes() {
        ProfileXRay x = new XRayCalculator(ZoneOffset.UTC).calculate(withVersus());

        String md = new XRayMarkdownRenderer(ZoneId.of("UTC")).render(x);

        assertThat(md).contains("## Seus padrões (últimas 4 partidas)",
                "| Ogre Magi | 6 | 16,7% | mais perde |",
                "| 40 a 50 min | 4 | 50,0% | 4,0 |",
                "| derrota | 1 | 100,0% |",
                "| 3ª partida | 1 | 0,0% | 4,0 |",
                "| tarde (12h às 18h) | 4 | 50,0% | 4,0 |");
        assertThat(md.indexOf("## Seus padrões")).isGreaterThan(md.indexOf("## Partidas com replay analisado"));
    }

    @Test
    void horarioUsaOFusoDoJogador() {
        Patterns p = new XRayCalculator(ZoneId.of("America/Sao_Paulo")).calculate(withVersus()).patterns();

        assertThat(p.byPeriod()).extracting(b -> b.result().games()).as("12h UTC é 9h em São Paulo")
                .containsExactly(0, 4, 0, 0);
    }
}
