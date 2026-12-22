package com.dota2coach.api.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroStatsResponse;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.core.model.HeroMovers;
import com.dota2coach.core.model.HeroMovers.Mover;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Quem subiu e quem caiu. A OpenDota só dá os números do momento, então o app guarda as escolhas e vitórias de cada
 * herói por patch (a última leitura do patch fica) e compara com o patch anterior. Também compara o começo e o fim
 * dos últimos dias, pela tendência diária que a OpenDota manda.
 */
@Service
public class HeroMoversService {

    /** Mínimo de partidas públicas para um herói entrar na comparação. */
    static final long MIN_GAMES = 1_000;

    private final OpenDotaClient openDota;
    private final MetaService meta;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final Cache<String, HeroMovers> cache =
            Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(1)).maximumSize(1).build();

    public HeroMoversService(OpenDotaClient openDota, MetaService meta, JdbcTemplate jdbc, Clock clock) {
        this.openDota = openDota;
        this.meta = meta;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public HeroMovers movers() {
        return cache.get("all", k -> load());
    }

    HeroMovers load() {
        String patch = meta.current().patch();
        List<OpenDotaHeroStatsResponse> stats =
                openDota.getHeroStats().stream().filter(h -> h != null && h.id() > 0).toList();
        if (patch != null) {
            save(patch, stats);
        }
        String previous = patch == null ? null : previousPatch(patch);
        List<Mover> sincePatch = previous == null ? List.of() : sincePatch(stats, load(previous));
        return new HeroMovers(patch, previous, sincePatch, thisWeek(stats));
    }

    private void save(String patch, List<OpenDotaHeroStatsResponse> stats) {
        Timestamp now = Timestamp.from(clock.instant());
        for (OpenDotaHeroStatsResponse h : stats) {
            long picks = sum(h.bracketPicks());
            long wins = sum(h.bracketWins());
            int updated = jdbc.update(
                    "update hero_patch_stats set picks = ?, wins = ?, updated_at = ? where patch = ? and hero_id = ?",
                    picks, wins, now, patch, h.id());
            if (updated == 0) {
                jdbc.update("insert into hero_patch_stats (patch, hero_id, picks, wins, updated_at) values (?, ?, ?, ?, ?)",
                        patch, h.id(), picks, wins, now);
            }
        }
    }

    private String previousPatch(String patch) {
        List<String> found = jdbc.queryForList("select patch from hero_patch_stats where patch <> ? group by patch "
                + "order by max(updated_at) desc limit 1", String.class, patch);
        return found.isEmpty() ? null : found.getFirst();
    }

    private Map<Integer, long[]> load(String patch) {
        Map<Integer, long[]> out = new HashMap<>();
        jdbc.query("select hero_id, picks, wins from hero_patch_stats where patch = ?",
                rs -> {
                    out.put(rs.getInt("hero_id"), new long[] {rs.getLong("picks"), rs.getLong("wins")});
                },
                patch);
        return out;
    }

    static List<Mover> sincePatch(List<OpenDotaHeroStatsResponse> stats, Map<Integer, long[]> previous) {
        List<Mover> out = new ArrayList<>();
        for (OpenDotaHeroStatsResponse h : stats) {
            long picks = sum(h.bracketPicks());
            long[] before = previous.get(h.id());
            if (before != null && picks >= MIN_GAMES && before[0] >= MIN_GAMES) {
                out.add(new Mover(h.id(), sum(h.bracketWins()) / (double) picks, before[1] / (double) before[0],
                        picks));
            }
        }
        return sorted(out);
    }

    /**
     * Compara a primeira metade dos dias com a segunda. O último dia da OpenDota ainda está em andamento e fica de
     * fora.
     */
    static List<Mover> thisWeek(List<OpenDotaHeroStatsResponse> stats) {
        List<Mover> out = new ArrayList<>();
        for (OpenDotaHeroStatsResponse h : stats) {
            int days = Math.min(h.pubPickTrend().size(), h.pubWinTrend().size()) - 1;
            if (days < 2) {
                continue;
            }
            int half = days / 2;
            long earlyPicks = 0;
            long earlyWins = 0;
            long latePicks = 0;
            long lateWins = 0;
            for (int d = 0; d < days; d++) {
                if (d < half) {
                    earlyPicks += h.pubPickTrend().get(d);
                    earlyWins += h.pubWinTrend().get(d);
                } else if (d >= days - half) {
                    latePicks += h.pubPickTrend().get(d);
                    lateWins += h.pubWinTrend().get(d);
                }
            }
            if (earlyPicks >= MIN_GAMES && latePicks >= MIN_GAMES) {
                out.add(new Mover(h.id(), lateWins / (double) latePicks, earlyWins / (double) earlyPicks,
                        latePicks));
            }
        }
        return sorted(out);
    }

    private static List<Mover> sorted(List<Mover> movers) {
        return movers.stream().sorted(Comparator.comparingDouble(Mover::delta).reversed()).toList();
    }

    private static long sum(Map<Integer, Integer> byBracket) {
        return byBracket.values().stream().mapToLong(Integer::longValue).sum();
    }
}
