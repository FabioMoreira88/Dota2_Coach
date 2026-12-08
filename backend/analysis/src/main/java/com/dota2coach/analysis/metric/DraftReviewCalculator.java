package com.dota2coach.analysis.metric;

import com.dota2coach.analysis.metric.MatchAnalysis.Context;
import com.dota2coach.analysis.metric.MatchAnalysis.DamageShare;
import com.dota2coach.analysis.metric.MatchAnalysis.DraftFit;
import com.dota2coach.analysis.metric.MatchAnalysis.DraftReview;
import com.dota2coach.analysis.metric.MatchAnalysis.Pick;
import com.dota2coach.analysis.metric.MatchAnalysis.RoleCount;
import com.dota2coach.analysis.metric.MatchAnalysis.TeamProfile;
import com.dota2coach.core.model.HeroMatchups;
import com.dota2coach.core.model.MatchPlayer;
import com.dota2coach.core.model.MatchSnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Revisão do draft depois da partida: como o seu herói se saía contra os 5 adversários, como teriam se saído
 * outros heróis do seu pool e o que faltou em cada composição. É para aprender para os próximos drafts, nunca
 * para usar durante um draft.
 */
final class DraftReviewCalculator {

    /** Partidas públicas de um confronto para usá-lo. */
    static final int MIN_MATCHUP_GAMES = MatchContextCalculator.MIN_MATCHUP_GAMES;
    /** Diferença de vitória média nos confrontos para dizer que outro herói do pool encaixava melhor. */
    static final double BETTER_BY = 0.02;
    /** Acima disso o dano de um time ficou concentrado num tipo só. */
    static final double CONCENTRATED_DAMAGE = 0.7;

    private DraftReviewCalculator() {}

    static DraftReview calculate(MatchSnapshot snapshot, MatchPlayer me, Context context, ProfileXRay latestXRay) {
        List<MatchPlayer> enemies = snapshot.match().players().stream().filter(p -> p.side() != me.side()).toList();
        Set<String> known = enemiesPickedBefore(context);
        Integer knownCount = known == null ? null : known.size();
        Set<Integer> knownIds = new HashSet<>();
        if (known != null) {
            enemies.stream().filter(e -> known.contains(snapshot.heroName(e.heroId())))
                    .forEach(e -> knownIds.add(e.heroId()));
        }
        Map<Integer, ProfileXRay.HeroLine> pool = new HashMap<>();
        if (latestXRay != null) {
            latestXRay.heroes().forEach(h -> pool.put(h.heroId(), h));
        }

        DraftFit yours = fit(snapshot, me.heroId(), snapshot.playerMatchups(), enemies, knownIds, known != null,
                pool.get(me.heroId()));
        List<DraftFit> alternatives = new ArrayList<>();
        snapshot.poolMatchups().forEach((heroId, matchups) -> alternatives.add(
                fit(snapshot, heroId, matchups, enemies, knownIds, known != null, pool.get(heroId))));
        alternatives.removeIf(a -> a.matchupWinRate() == null);
        alternatives.sort(Comparator.comparingDouble(DraftFit::matchupWinRate).reversed()
                .thenComparing(DraftFit::heroName));
        boolean betterInPool = yours.matchupWinRate() != null && alternatives.stream()
                .anyMatch(a -> a.matchupWinRate() >= yours.matchupWinRate() + BETTER_BY);

        List<String> yourTeamGaps = context.teams().isEmpty() ? List.of() : gaps(context.teams().get(0));
        List<String> enemyTeamGaps = context.teams().size() < 2 ? List.of() : gaps(context.teams().get(1));
        return new DraftReview(knownCount, yours, alternatives, betterInPool, yourTeamGaps, enemyTeamGaps);
    }

    /** Nomes dos adversários escolhidos antes de você, ou nulo se a ordem dos picks não é conhecida. */
    static Set<String> enemiesPickedBefore(Context context) {
        if (!context.pickOrderKnown()) {
            return null;
        }
        Set<String> before = new HashSet<>();
        for (Pick p : context.picks()) {
            if (p.you()) {
                return before;
            }
            if (!p.yourTeam()) {
                before.add(p.heroName());
            }
        }
        return null;
    }

    private static DraftFit fit(MatchSnapshot snapshot, int heroId, HeroMatchups matchups, List<MatchPlayer> enemies,
            Set<Integer> knownIds, boolean orderKnown, ProfileXRay.HeroLine line) {
        List<HeroMatchups.Record> all = new ArrayList<>();
        List<HeroMatchups.Record> known = new ArrayList<>();
        if (matchups != null && matchups.heroId() == heroId) {
            for (MatchPlayer enemy : enemies) {
                HeroMatchups.Record r = matchups.againstHero().get(enemy.heroId());
                if (r != null && r.games() >= MIN_MATCHUP_GAMES) {
                    all.add(r);
                    if (knownIds.contains(enemy.heroId())) {
                        known.add(r);
                    }
                }
            }
        }
        return new DraftFit(snapshot.heroName(heroId), average(all), all.size(),
                orderKnown && !known.isEmpty() ? average(known) : null, known.size(),
                line == null ? null : line.recent(), line == null ? null : line.bracketWinRate());
    }

    private static Double average(List<HeroMatchups.Record> records) {
        OptionalDouble avg = records.stream().mapToDouble(HeroMatchups.Record::winRate).average();
        return avg.isPresent() ? avg.getAsDouble() : null;
    }

    /** O que faltou numa composição, pelas funções oficiais dos heróis e pelo tipo de dano causado. */
    static List<String> gaps(TeamProfile team) {
        List<String> gaps = new ArrayList<>();
        int initiators = count(team, "Iniciador");
        int disablers = count(team, "Controle (disabler)");
        int durable = count(team, "Resistente");
        if (initiators == 0) {
            gaps.add("nenhum herói com a função Iniciador");
        }
        if (disablers <= 1) {
            gaps.add(disablers == 0 ? "nenhum herói com a função Controle" : "só 1 herói com a função Controle");
        }
        if (durable == 0) {
            gaps.add("nenhum herói com a função Resistente (linha de frente)");
        }
        DamageShare d = team.damageDealt();
        if (d.total() > 0) {
            if (d.physical() > CONCENTRATED_DAMAGE) {
                gaps.add("dano concentrado em físico (" + Math.round(d.physical() * 100) + "%)");
            } else if (d.magical() > CONCENTRATED_DAMAGE) {
                gaps.add("dano concentrado em mágico (" + Math.round(d.magical() * 100) + "%)");
            }
        }
        return gaps;
    }

    private static int count(TeamProfile team, String role) {
        return team.roles().stream().filter(r -> r.role().equals(role)).mapToInt(RoleCount::heroes).sum();
    }
}
