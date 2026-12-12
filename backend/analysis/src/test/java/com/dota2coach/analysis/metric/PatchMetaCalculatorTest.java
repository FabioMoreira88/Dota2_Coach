package com.dota2coach.analysis.metric;

import static com.dota2coach.analysis.support.Snapshots.AXE;
import static com.dota2coach.analysis.support.Snapshots.OGRE;
import static com.dota2coach.analysis.support.Snapshots.SNIPER;
import static com.dota2coach.analysis.support.Snapshots.match;
import static com.dota2coach.analysis.support.Snapshots.snapshot;
import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.analysis.metric.ProfileXRay.CounterLine;
import com.dota2coach.analysis.metric.ProfileXRay.MetaHero;
import com.dota2coach.analysis.metric.ProfileXRay.PatchMetaView;
import com.dota2coach.analysis.metric.ProfileXRay.PoolSuggestion;
import com.dota2coach.analysis.report.XRayMarkdownRenderer;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.RankBracket;
import com.dota2coach.core.model.Hero;
import com.dota2coach.core.model.HeroMatchups;
import com.dota2coach.core.model.HeroMeta;
import com.dota2coach.core.model.HeroMeta.PickWin;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.PatchMeta;
import com.dota2coach.core.model.ProfileSnapshot;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PatchMetaCalculatorTest {

    private static final int INVOKER = 74;
    private static final int STORM = 17;
    private static final int QOP = 39;
    private static final int NICHE = 11;
    private static final int FILLER = 999;

    /**
     * Jogador de Lenda com 5 partidas de Sniper (4 vitórias). Na faixa: Invoker e Sniper vencem 54%, Storm 51%,
     * Queen of Pain 45%; um herói de nicho quase não aparece. O Axe vence só 40% contra o Storm.
     */
    private static ProfileSnapshot snapshotWithMeta() {
        List<MatchRecord> matches = List.of(match(5, SNIPER, true, 1), match(4, SNIPER, true, 2),
                match(3, SNIPER, true, 3), match(2, SNIPER, true, 4), match(1, SNIPER, false, 5));
        ProfileSnapshot base = snapshot(53, matches);
        Map<Integer, Hero> heroes = new HashMap<>(base.heroes());
        heroes.put(INVOKER, new Hero(INVOKER, "Invoker", "all", List.of("Carry", "Nuker", "Disabler", "Escape")));
        heroes.put(STORM, new Hero(STORM, "Storm Spirit", "int",
                List.of("Carry", "Escape", "Nuker", "Initiator", "Disabler")));
        heroes.put(QOP, new Hero(QOP, "Queen of Pain", "int", List.of("Carry", "Nuker", "Escape")));
        heroes.put(NICHE, new Hero(NICHE, "Shadow Fiend", "agi", List.of("Carry", "Nuker")));
        Map<Integer, HeroMeta> meta = Map.of(
                SNIPER, legend(SNIPER, 1000, 540), INVOKER, legend(INVOKER, 1000, 540),
                STORM, legend(STORM, 1000, 510), QOP, legend(QOP, 1000, 450), NICHE, legend(NICHE, 10, 9),
                OGRE, legend(OGRE, 600, 270), AXE, legend(AXE, 400, 200), FILLER, legend(FILLER, 20000, 10000));
        Map<Integer, PickWin> mid = Map.of(INVOKER, new PickWin(500, 270), STORM, new PickWin(400, 200),
                QOP, new PickWin(300, 150), SNIPER, new PickWin(200, 100), OGRE, new PickWin(5, 1),
                NICHE, new PickWin(100, 90));
        PatchMeta patch = new PatchMeta("7.40", Instant.parse("2026-10-20T20:00:00Z"), Map.of(Lane.MID_LANE, mid),
                Map.of(AXE, new HeroMatchups(AXE, Map.of(STORM, new HeroMatchups.Record(100, 40),
                        INVOKER, new HeroMatchups.Record(20, 5)))));
        return new ProfileSnapshot(base.player(), base.matches(), heroes, base.items(), meta, base.itemPopularity(),
                base.benchmarks(), base.matchDetails(), base.collectedAt(), Map.of(), patch);
    }

    private static HeroMeta legend(int heroId, int picks, int wins) {
        return new HeroMeta(heroId, Map.of(RankBracket.LEGEND, new PickWin(picks, wins)), PickWin.NONE);
    }

    @Test
    void metaDaPosicaoSeusHeroisESugestoes() {
        PatchMetaView pm = new XRayCalculator().calculate(snapshotWithMeta(), Position.MID).patchMeta();

        assertThat(pm.patch()).isEqualTo("7.40");
        assertThat(pm.lane()).isEqualTo(Lane.MID_LANE);
        assertThat(pm.topForPosition()).extracting(MetaHero::name)
                .as("só heróis do meio (Ogre tem poucas partidas na rota) e com presença de 3% ou mais")
                .containsExactly("Invoker", "Sniper", "Storm Spirit", "Queen of Pain");
        assertThat(pm.topForPosition().get(0).laneWinRate()).isEqualTo(0.54);
        assertThat(pm.yourHeroes()).extracting(MetaHero::name, h -> h.yourRecent().games())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Sniper", 5));
        assertThat(pm.suggestions()).as("Sniper já é do pool; Queen of Pain vence menos de 50%")
                .containsExactly(
                        new PoolSuggestion(STORM, "Storm Spirit", 0.51, 0.5, null,
                                List.of(new CounterLine("Axe", 100, 0.4))),
                        new PoolSuggestion(INVOKER, "Invoker", 0.54, 0.54, "Sniper", List.of()));
    }

    @Test
    void suporteUsaAFuncaoOficialESemPosicaoNaoHaSugestoes() {
        PatchMetaView support = new XRayCalculator().calculate(snapshotWithMeta(), Position.HARD_SUPPORT)
                .patchMeta();
        assertThat(support.lane()).isNull();
        assertThat(support.topForPosition()).extracting(MetaHero::name).containsExactly("Ogre Magi");

        PatchMetaView none = new XRayCalculator().calculate(snapshotWithMeta(), null).patchMeta();
        assertThat(none.suggestions()).isEmpty();
        assertThat(none.topForPosition()).extracting(MetaHero::name).contains("Axe", "Ogre Magi");
    }

    @Test
    void naPosicaoDeCoreOPoolSoTemHeroisJogadosNaRotaDela() {
        ProfileSnapshot base = snapshotWithMeta();
        List<MatchRecord> matches = new java.util.ArrayList<>(base.matches());
        // Ogre jogado 3 vezes na rota difícil (suporte); Sniper sem rota conhecida continua contando.
        matches.add(match(6, OGRE, true, 6, Lane.OFF_LANE, List.of()));
        matches.add(match(7, OGRE, false, 7, Lane.OFF_LANE, List.of()));
        matches.add(match(8, OGRE, true, 8, Lane.MID_LANE, List.of()));
        ProfileSnapshot withOgre = new ProfileSnapshot(base.player(), matches, base.heroes(), base.items(),
                base.heroMeta(), base.itemPopularity(), base.benchmarks(), base.matchDetails(), base.collectedAt(),
                Map.of(), base.patchMeta());

        ProfileXRay mid = new XRayCalculator().calculate(withOgre, Position.MID);
        ProfileXRay.HeroLine ogre = mid.heroes().stream().filter(h -> h.heroId() == OGRE).findFirst().orElseThrow();
        assertThat(ogre.mainLane()).isEqualTo(Lane.OFF_LANE);
        assertThat(mid.patchMeta().yourHeroes()).extracting(MetaHero::name).containsExactly("Sniper");

        ProfileXRay offlane = new XRayCalculator().calculate(withOgre, Position.OFFLANE);
        assertThat(offlane.patchMeta().yourHeroes()).extracting(MetaHero::name).contains("Ogre Magi");
        assertThat(ogre.playedIn(Position.HARD_SUPPORT)).as("nos suportes a rota não decide").isTrue();
    }

    @Test
    void similaridadePelasFuncoesOficiais() {
        Hero a = new Hero(1, "A", "agi", List.of("Carry", "Nuker"));
        Hero b = new Hero(2, "B", "agi", List.of("Carry", "Nuker", "Escape", "Disabler"));
        assertThat(PatchMetaCalculator.similarity(a, b)).isEqualTo(0.5);
        assertThat(PatchMetaCalculator.similarity(a, null)).isZero();
    }

    @Test
    void relatorioMostraOMetaEAsSugestoes() {
        ProfileXRay x = new XRayCalculator().calculate(snapshotWithMeta(), Position.MID);

        String md = new XRayMarkdownRenderer(ZoneId.of("UTC")).render(x);

        assertThat(md).contains("## Meta do patch 7.40 (desde 20/10/2026)",
                "### Heróis mais fortes para a sua posição (Meio (posição 2)) na faixa Lenda",
                "| Herói | Vitória na faixa | Presença | Vitória na rota |",
                "| Invoker | 54,0% | 40,0% | 54,0% |",
                "### Seus heróis neste patch",
                "| Sniper | 5 | 80,0% | 54,0% | forte |",
                "### Heróis para treinar no seu pool",
                "não picks para o draft",
                "- **Storm Spirit**: vence 51,0% na faixa Lenda e 50,0% na rota; bom contra Axe, que você enfrenta "
                        + "mal (Axe vence 40,0% em 100 partidas contra ele).",
                "- **Invoker**: vence 54,0% na faixa Lenda e 54,0% na rota; funções parecidas com Sniper, em que "
                        + "você vai bem.");
        assertThat(md.indexOf("## Meta do patch")).isGreaterThan(md.indexOf("## Seus padrões"));
    }

    @Test
    void raioXSemPosicaoPedeAPosicao() {
        String md = new XRayMarkdownRenderer(ZoneId.of("UTC"))
                .render(new XRayCalculator().calculate(snapshotWithMeta(), null));

        assertThat(md).contains("### Heróis mais fortes no patch na faixa Lenda",
                "Informe a sua posição principal para ver heróis sugeridos para ela.");
    }
}
