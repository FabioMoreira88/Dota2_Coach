package com.dota2coach.analysis.metric;

import com.dota2coach.analysis.metric.ProfileXRay.PatternBucket;
import com.dota2coach.analysis.metric.ProfileXRay.Patterns;
import com.dota2coach.analysis.metric.ProfileXRay.VersusLine;
import com.dota2coach.core.model.HeroVersus;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.ProfileSnapshot;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Padrões das partidas recentes, sem texto: o coach interpreta. */
final class PatternCalculator {

    /** Intervalo máximo entre o fim de uma partida e o início da próxima para contar como a mesma sessão. */
    static final Duration SESSION_GAP = Duration.ofMinutes(60);
    static final int[] DURATION_LIMITS_MIN = {30, 40, 50};

    private PatternCalculator() {}

    /** @param recent partidas recentes, da mais recente para a mais antiga */
    static Patterns calculate(ProfileSnapshot snapshot, List<MatchRecord> recent, ZoneId zone) {
        List<MatchRecord> chronological = recent.stream()
                .sorted(Comparator.comparing(MatchRecord::startTime)).toList();
        WinLoss afterWin = WinLoss.EMPTY;
        WinLoss afterLoss = WinLoss.EMPTY;
        Map<String, List<MatchRecord>> bySession = buckets("1ª partida da sessão", "2ª partida", "3ª partida",
                "4ª partida ou mais");
        int sessionGame = 0;
        MatchRecord previous = null;
        for (MatchRecord m : chronological) {
            boolean sameSession = previous != null
                    && !m.startTime().isAfter(previous.startTime().plus(previous.duration()).plus(SESSION_GAP));
            sessionGame = sameSession ? sessionGame + 1 : 1;
            if (sameSession) {
                if (previous.won()) {
                    afterWin = afterWin.plus(m.won());
                } else {
                    afterLoss = afterLoss.plus(m.won());
                }
            }
            new ArrayList<>(bySession.values()).get(Math.min(sessionGame, 4) - 1).add(m);
            previous = m;
        }

        Map<String, List<MatchRecord>> byDuration = buckets("menos de 30 min", "30 a 40 min", "40 a 50 min",
                "50 min ou mais");
        Map<String, List<MatchRecord>> byPeriod = buckets("madrugada (0h às 6h)", "manhã (6h às 12h)",
                "tarde (12h às 18h)", "noite (18h às 24h)");
        List<List<MatchRecord>> durationLists = new ArrayList<>(byDuration.values());
        List<List<MatchRecord>> periodLists = new ArrayList<>(byPeriod.values());
        for (MatchRecord m : recent) {
            durationLists.get(durationIndex(m.durationMinutes())).add(m);
            periodLists.get(m.startTime().atZone(zone).getHour() / 6).add(m);
        }

        return new Patterns(recent.size(), versus(snapshot), toBuckets(byDuration), afterWin, afterLoss,
                toBuckets(bySession), toBuckets(byPeriod));
    }

    static int durationIndex(double minutes) {
        for (int i = 0; i < DURATION_LIMITS_MIN.length; i++) {
            if (minutes < DURATION_LIMITS_MIN[i]) {
                return i;
            }
        }
        return DURATION_LIMITS_MIN.length;
    }

    private static List<VersusLine> versus(ProfileSnapshot snapshot) {
        return snapshot.recentVersus().values().stream()
                .filter(v -> v.againstGames() > 0)
                .map(v -> new VersusLine(v.heroId(), snapshot.heroName(v.heroId()), v.againstGames(),
                        v.againstWins()))
                .sorted(Comparator.comparingInt(VersusLine::games).reversed().thenComparing(VersusLine::heroName))
                .toList();
    }

    private static Map<String, List<MatchRecord>> buckets(String... labels) {
        Map<String, List<MatchRecord>> map = new LinkedHashMap<>();
        for (String label : labels) {
            map.put(label, new ArrayList<>());
        }
        return map;
    }

    private static List<PatternBucket> toBuckets(Map<String, List<MatchRecord>> groups) {
        return groups.entrySet().stream().map(e -> {
            WinLoss result = WinLoss.EMPTY;
            for (MatchRecord m : e.getValue()) {
                result = result.plus(m.won());
            }
            double deaths = e.getValue().stream().mapToInt(MatchRecord::deaths).average().orElse(0);
            return new PatternBucket(e.getKey(), result, deaths);
        }).toList();
    }

    /** Heróis enfrentados por id, para a análise de partida. */
    static Map<Integer, VersusLine> versusById(Patterns patterns) {
        return patterns.versus().stream()
                .collect(java.util.stream.Collectors.toMap(VersusLine::heroId, Function.identity(), (a, b) -> a));
    }
}
