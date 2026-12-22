package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.mapper.OpenDotaMatchMapper;
import com.dota2coach.collector.mapper.OpenDotaReferenceMapper;
import com.dota2coach.core.enums.BenchmarkMetric;
import com.dota2coach.core.model.HeroBenchmark;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.game.HeroComparison;
import com.dota2coach.core.model.game.HeroComparison.Metric;
import com.dota2coach.core.model.game.HeroComparison.Point;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.ToDoubleFunction;

/**
 * Compara as últimas partidas do jogador com um herói com os percentis públicos do herói na OpenDota. Os percentis
 * ficam em cache por um dia e as partidas do jogador por alguns minutos.
 */
public class HeroComparisonService {

    /** Quantas partidas recentes do jogador com o herói entram na média. */
    static final int GAMES = 20;

    private final OpenDotaClient openDota;
    private final Cache<Integer, HeroBenchmark> benchmarks;
    private final Cache<Key, HeroComparison> comparisons;

    /** Chave do cache das comparações: a conta e o herói. */
    public record Key(long accountId, int heroId) {}

    public HeroComparisonService(OpenDotaClient openDota, Cache<Integer, HeroBenchmark> benchmarks,
            Cache<Key, HeroComparison> comparisons) {
        this.openDota = openDota;
        this.benchmarks = benchmarks;
        this.comparisons = comparisons;
    }

    public HeroComparison compare(long accountId, int heroId) {
        return comparisons.get(new Key(accountId, heroId), this::load);
    }

    private HeroComparison load(Key key) {
        List<MatchRecord> games = OpenDotaMatchMapper.toMatchRecords(
                        openDota.getRecentMatchesOnHero(key.accountId(), key.heroId(), GAMES)).stream()
                .filter(m -> m.heroId() == key.heroId() && m.durationMinutes() > 0)
                .toList();
        if (games.isEmpty()) {
            return new HeroComparison(key.heroId(), 0, List.of());
        }
        HeroBenchmark benchmark = benchmarks.get(key.heroId(),
                id -> OpenDotaReferenceMapper.toHeroBenchmark(id, openDota.getBenchmarks(id)));
        List<Metric> metrics = new ArrayList<>();
        for (BenchmarkMetric metric : BenchmarkMetric.values()) {
            double yours = average(games, m -> value(metric, m));
            OptionalDouble percentile = benchmark.percentileOf(metric, yours);
            if (percentile.isEmpty()) {
                continue;
            }
            List<Point> curve = benchmark.byMetric().getOrDefault(metric, List.of()).stream()
                    .map(p -> new Point(p.percentile(), p.value()))
                    .toList();
            metrics.add(new Metric(metric.openDotaKey(), metric.label(), metric.higherIsBetter(), yours,
                    percentile.getAsDouble(), curve));
        }
        return new HeroComparison(key.heroId(), games.size(), metrics);
    }

    static double value(BenchmarkMetric metric, MatchRecord m) {
        double minutes = m.durationMinutes();
        return switch (metric) {
            case GOLD_PER_MIN -> m.goldPerMin();
            case XP_PER_MIN -> m.xpPerMin();
            case LAST_HITS_PER_MIN -> m.lastHits() / minutes;
            case HERO_DAMAGE_PER_MIN -> m.heroDamage() / minutes;
            case DEATHS_PER_MIN -> m.deaths() / minutes;
        };
    }

    private static double average(List<MatchRecord> games, ToDoubleFunction<MatchRecord> f) {
        return games.stream().mapToDouble(f).average().orElse(0);
    }
}
