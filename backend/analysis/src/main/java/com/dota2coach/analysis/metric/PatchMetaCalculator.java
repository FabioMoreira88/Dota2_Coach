package com.dota2coach.analysis.metric;

import com.dota2coach.analysis.metric.ProfileXRay.CounterLine;
import com.dota2coach.analysis.metric.ProfileXRay.HeroLine;
import com.dota2coach.analysis.metric.ProfileXRay.MetaHero;
import com.dota2coach.analysis.metric.ProfileXRay.PatchMetaView;
import com.dota2coach.analysis.metric.ProfileXRay.PoolSuggestion;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.Hero;
import com.dota2coach.core.model.HeroMatchups;
import com.dota2coach.core.model.HeroMeta.PickWin;
import com.dota2coach.core.model.PatchMeta;
import com.dota2coach.core.model.ProfileSnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Meta do patch para a posição informada pelo jogador e heróis para treinar no pool. Tudo é preparação fora da
 * partida: nada aqui é sugestão de pick durante o draft.
 */
final class PatchMetaCalculator {

    /** Fração mínima das partidas da faixa em que o herói aparece, para não sugerir heróis de nicho. */
    static final double MIN_PICK_RATE = 0.03;
    /** Fração mínima das partidas da rota jogadas pelo herói para ele contar como herói daquela rota. */
    static final double MIN_LANE_SHARE = 0.01;
    /** Partidas recentes com o herói para ele contar como parte do seu pool. */
    static final int POOL_GAMES = 3;
    /** Partidas públicas de um confronto para usá-lo. */
    static final int MIN_MATCHUP_GAMES = 30;
    /** Abaixo disso o inimigo vai mal contra o herói sugerido. */
    static final double COUNTER_WIN_RATE = 0.48;
    /** Parte das funções oficiais em comum para dizer que dois heróis são parecidos. */
    static final double SIMILAR_ROLES = 0.5;
    static final int TOP_FOR_POSITION = 8;
    static final int YOUR_HEROES = 5;
    static final int SUGGESTIONS = 4;

    private PatchMetaCalculator() {}

    static PatchMetaView calculate(
            ProfileSnapshot snapshot, Position position, List<HeroLine> heroes, XRayCalculator.MetaView meta) {
        PatchMeta patch = snapshot.patchMeta();
        Lane lane = lane(position);
        Map<Integer, PickWin> laneMeta = lane == null ? Map.of() : patch.byLane().getOrDefault(lane, Map.of());
        long laneTotal = laneMeta.values().stream().mapToLong(PickWin::picks).sum();

        Predicate<Hero> forPosition = forPosition(position, laneMeta, laneTotal);
        List<MetaHero> candidates = snapshot.heroes().values().stream()
                .filter(forPosition)
                .filter(h -> meta.pickRate(h.id()) != null && meta.pickRate(h.id()) >= MIN_PICK_RATE)
                .map(h -> metaHero(h.id(), h.name(), meta, laneMeta, null))
                .sorted(Comparator.comparingDouble(MetaHero::bracketWinRate).reversed()
                        .thenComparing(MetaHero::name))
                .toList();

        List<HeroLine> pool = heroes.stream().filter(h -> h.recent().games() >= POOL_GAMES).toList();
        List<HeroLine> poolForPosition = pool.stream().filter(h -> playedIn(h, position)).toList();
        List<MetaHero> yours = poolForPosition.stream()
                .limit(YOUR_HEROES)
                .filter(h -> meta.winRate(h.heroId()) != null)
                .map(h -> metaHero(h.heroId(), h.name(), meta, laneMeta, h.recent()))
                .toList();

        List<PoolSuggestion> suggestions = position == null ? List.of()
                : suggestions(snapshot, candidates, pool, poolForPosition, patch.enemyMatchups());
        return new PatchMetaView(patch.patch(), patch.patchSince(), lane, laneTotal > 0,
                candidates.stream().limit(TOP_FOR_POSITION).toList(), yours, suggestions);
    }

    /**
     * Se o herói do pool conta para a posição: nas posições 1 a 3, só quando o jogador mais jogou com ele na rota
     * da posição. Sem rota conhecida (partidas sem replay analisado, Raio-X antigo), conta, para não esconder o
     * herói sem motivo. Nos suportes, rota não separa a posição 4 da 3 nem a 5 da 1, então todos contam.
     */
    static boolean playedIn(HeroLine hero, Position position) {
        Lane lane = lane(position);
        return lane == null || hero.mainLane() == null || hero.mainLane() == lane;
    }

    static Lane lane(Position position) {
        if (position == null) {
            return null;
        }
        return switch (position) {
            case CARRY -> Lane.SAFE_LANE;
            case MID -> Lane.MID_LANE;
            case OFFLANE -> Lane.OFF_LANE;
            case SOFT_SUPPORT, HARD_SUPPORT -> null;
        };
    }

    /**
     * Heróis da posição: nas posições 1 a 3, os que aparecem na rota; sem dados da rota, quem tem a função
     * oficial Carry na posição 1 e todos nas posições 2 e 3; nos suportes, quem tem a função oficial Support.
     */
    private static Predicate<Hero> forPosition(Position position, Map<Integer, PickWin> laneMeta, long laneTotal) {
        if (position == null) {
            return h -> true;
        }
        if (!position.core()) {
            return h -> h.roles().contains("Support");
        }
        if (laneTotal > 0) {
            return h -> laneMeta.getOrDefault(h.id(), PickWin.NONE).picks() >= MIN_LANE_SHARE * laneTotal;
        }
        return position == Position.CARRY ? h -> h.roles().contains("Carry") : h -> true;
    }

    private static MetaHero metaHero(
            int heroId, String name, XRayCalculator.MetaView meta, Map<Integer, PickWin> laneMeta, WinLoss recent) {
        PickWin lane = laneMeta.getOrDefault(heroId, PickWin.NONE);
        return new MetaHero(heroId, name, meta.winRate(heroId), meta.pickRate(heroId) == null ? 0 : meta.pickRate(heroId),
                lane.picks() == 0 ? null : lane.winRate(), lane.picks(), recent);
    }

    /**
     * Heróis da posição fora do seu pool, que vencem 50% ou mais na sua faixa. Ganham pontos pela vitória na
     * faixa, por serem parecidos com um herói em que você vai bem e por irem bem contra os inimigos que mais
     * vencem você.
     */
    private static List<PoolSuggestion> suggestions(ProfileSnapshot snapshot, List<MetaHero> candidates,
            List<HeroLine> pool, List<HeroLine> poolForPosition, Map<Integer, HeroMatchups> enemyMatchups) {
        Set<Integer> inPool = new HashSet<>();
        pool.forEach(h -> inPool.add(h.heroId()));
        List<HeroLine> best = poolForPosition.stream()
                .filter(h -> h.recent().games() >= 5 && h.recent().winRate() >= 0.5)
                .sorted(Comparator.comparingDouble((HeroLine h) -> h.recent().winRate()).reversed())
                .limit(3)
                .toList();
        if (best.isEmpty()) {
            best = poolForPosition.stream().limit(3).toList();
        }

        List<Scored> scored = new ArrayList<>();
        for (MetaHero c : candidates) {
            if (inPool.contains(c.heroId()) || c.bracketWinRate() < 0.5) {
                continue;
            }
            double score = (c.bracketWinRate() - 0.5) * 100;
            String similarTo = null;
            double bestSimilarity = 0;
            for (HeroLine h : best) {
                double similarity = similarity(snapshot.heroes().get(c.heroId()), snapshot.heroes().get(h.heroId()));
                if (similarity >= SIMILAR_ROLES && similarity > bestSimilarity) {
                    bestSimilarity = similarity;
                    similarTo = h.name();
                }
            }
            score += 2 * bestSimilarity;
            List<CounterLine> counters = new ArrayList<>();
            for (HeroMatchups enemy : enemyMatchups.values()) {
                HeroMatchups.Record r = enemy.againstHero().get(c.heroId());
                if (r != null && r.games() >= MIN_MATCHUP_GAMES && r.winRate() < COUNTER_WIN_RATE) {
                    counters.add(new CounterLine(snapshot.heroName(enemy.heroId()), r.games(), r.winRate()));
                    score += (0.5 - r.winRate()) * 100;
                }
            }
            counters.sort(Comparator.comparingDouble(CounterLine::enemyWinRate));
            scored.add(new Scored(new PoolSuggestion(c.heroId(), c.name(), c.bracketWinRate(), c.laneWinRate(),
                    similarTo, counters), score));
        }
        return scored.stream()
                .sorted(Comparator.comparingDouble(Scored::score).reversed()
                        .thenComparing(s -> s.suggestion().name()))
                .limit(SUGGESTIONS)
                .map(Scored::suggestion)
                .toList();
    }

    /** Parte das funções oficiais em comum (Jaccard), de 0 a 1. */
    static double similarity(Hero a, Hero b) {
        if (a == null || b == null || a.roles().isEmpty() || b.roles().isEmpty()) {
            return 0;
        }
        Set<String> union = new HashSet<>(a.roles());
        union.addAll(b.roles());
        long common = a.roles().stream().distinct().filter(b.roles()::contains).count();
        return common / (double) union.size();
    }

    private record Scored(PoolSuggestion suggestion, double score) {}
}
