package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.client.stratz.StratzClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroMatchupResponse;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.HeroMatchupsView;
import com.dota2coach.core.model.game.HeroMatchupsView.Pair;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Confrontos de um herói: adversários pela OpenDota e, com a STRATZ configurada, aliados e vitória por item. Cada
 * lista leva só os pares com partidas suficientes para a taxa dizer algo. Fica em cache por um dia.
 */
public class HeroMatchupService {

    private static final Logger log = LoggerFactory.getLogger(HeroMatchupService.class);

    /** Quantos heróis ou itens em cada lista. */
    static final int TOP = 6;
    /** Mínimo de partidas para entrar numa lista, como fração das partidas do par mais jogado. */
    static final double MIN_SHARE = 0.1;
    /** Itens tão baratos ou tão comuns que não dizem nada sobre a vitória. */
    private static final int MIN_ITEM_MATCHES = 30;

    private final OpenDotaClient openDota;
    private final StratzClient stratz;
    private final Cache<Integer, HeroMatchupsView> cache;

    public HeroMatchupService(OpenDotaClient openDota, StratzClient stratz, Cache<Integer, HeroMatchupsView> cache) {
        this.openDota = openDota;
        this.stratz = stratz;
        this.cache = cache;
    }

    public HeroMatchupsView matchups(int heroId) {
        return cache.get(heroId, this::load);
    }

    private HeroMatchupsView load(int heroId) {
        List<Pair> versus = openDota.getHeroMatchups(heroId).stream()
                .filter(m -> m != null && m.heroId() != null && m.gamesPlayed() != null && m.wins() != null
                        && m.gamesPlayed() > 0)
                .map(HeroMatchupService::pair)
                .toList();
        long games = versus.stream().mapToLong(Pair::games).sum();
        double wins = versus.stream().mapToDouble(p -> p.games() * p.winRate()).sum();
        double heroWinRate = games == 0 ? 0 : wins / games;
        List<Pair> confiaveis = reliable(versus);

        List<Pair> allies = List.of();
        List<Pair> items = List.of();
        if (stratz != null) {
            try {
                allies = reliable(stratz.allies(heroId).stream().map(HeroMatchupService::pair).toList());
                items = stratz.itemWins(heroId).stream().map(HeroMatchupService::pair)
                        .filter(p -> p.games() >= MIN_ITEM_MATCHES).toList();
                items = reliable(items);
            } catch (ExternalServiceUnavailableException e) {
                log.warn("STRATZ indisponível para os confrontos do herói {}: {}", heroId, e.getMessage());
            }
        }
        return new HeroMatchupsView(heroId, heroWinRate, best(confiaveis), worst(confiaveis), best(allies),
                best(items), worst(items));
    }

    private static Pair pair(OpenDotaHeroMatchupResponse m) {
        return new Pair(m.heroId(), m.gamesPlayed(), m.wins() / (double) m.gamesPlayed());
    }

    private static Pair pair(StratzClient.Tally t) {
        return new Pair(t.id(), t.matches(), t.matches() == 0 ? 0 : t.wins() / (double) t.matches());
    }

    /** Só os pares com partidas suficientes: pelo menos 10% do par mais jogado. */
    static List<Pair> reliable(List<Pair> pairs) {
        int max = pairs.stream().mapToInt(Pair::games).max().orElse(0);
        double min = Math.max(1, max * MIN_SHARE);
        return pairs.stream().filter(Objects::nonNull).filter(p -> p.games() >= min).toList();
    }

    private static List<Pair> best(List<Pair> pairs) {
        return sorted(pairs.stream(), Comparator.comparingDouble(Pair::winRate).reversed());
    }

    private static List<Pair> worst(List<Pair> pairs) {
        return sorted(pairs.stream(), Comparator.comparingDouble(Pair::winRate));
    }

    private static List<Pair> sorted(Stream<Pair> pairs, Comparator<Pair> order) {
        return pairs.sorted(order.thenComparing(Comparator.comparingInt(Pair::games).reversed())).limit(TOP).toList();
    }
}
