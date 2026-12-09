package com.dota2coach.analysis.metric;

import com.dota2coach.analysis.metric.MatchAnalysis.GsiDeath;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiInsights;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiItem;
import com.dota2coach.analysis.metric.MatchAnalysis.GsiPhase;
import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.GsiTimeline;
import com.dota2coach.core.model.GsiTimeline.Sample;
import com.dota2coach.core.model.Item;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O que a gravação do GSI do jogador mostra e a OpenDota não: ouro parado, como estava cada morte (onde, com
 * quanto ouro, se havia buyback), minutos sem last hit e o segundo exato em que cada item ficou pronto.
 */
final class GsiInsightsCalculator {

    /** Ouro acima disso, vivo, conta como ouro parado. */
    static final int UNSPENT_GOLD = 2000;
    /** A partir deste minuto, um minuto inteiro vivo sem last hit conta como minuto sem farm. */
    static final int FARM_FROM_MINUTE = 10;
    static final int[] PHASE_LIMITS_MIN = {10, 20, 30};
    /** Folga, em segundos, para a gravação contar como a partida inteira e para achar o ponto dos 10 min. */
    static final int WHOLE_MATCH_SLACK = 60;
    static final int AT_10_SLACK = 5;

    private GsiInsightsCalculator() {}

    /**
     * @param durationSeconds duração da partida, para saber se a gravação cobre a partida inteira
     */
    static GsiInsights calculate(GsiTimeline timeline, Map<String, Item> itemsByKey, long durationSeconds) {
        List<Sample> playing = timeline.samples().stream().filter(s -> s.clock() >= 0).toList();
        if (playing.isEmpty()) {
            return null;
        }
        int secondsAlive = 0;
        int secondsDead = 0;
        int secondsUnspent = 0;
        List<GsiDeath> deaths = new ArrayList<>();
        Map<String, Integer> itemReady = new LinkedHashMap<>();
        Sample previous = null;
        for (Sample s : playing) {
            int elapsed = previous == null ? 1 : Math.max(1, s.clock() - previous.clock());
            if (s.alive()) {
                secondsAlive += elapsed;
                if (s.gold() >= UNSPENT_GOLD) {
                    secondsUnspent += elapsed;
                }
            } else {
                secondsDead += elapsed;
            }
            if (previous != null && previous.alive() && !s.alive()) {
                deaths.add(death(s, previous, timeline.side()));
            }
            List<String> owned = new ArrayList<>(s.items());
            owned.addAll(s.stash());
            for (String key : owned) {
                Item item = itemsByKey.get(key);
                if (item != null && XRayCalculator.isCoreItem(item)) {
                    itemReady.putIfAbsent(item.name(), s.clock());
                }
            }
            previous = s;
        }
        List<GsiItem> items = itemReady.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .map(e -> new GsiItem(e.getKey(), e.getValue()))
                .toList();
        boolean wholeMatch = playing.get(0).clock() <= WHOLE_MATCH_SLACK
                && playing.get(playing.size() - 1).clock() >= durationSeconds - WHOLE_MATCH_SLACK;
        Sample at10 = at(playing, FARM_FROM_MINUTE * 60);
        return new GsiInsights(phases(playing), secondsAlive, secondsDead, secondsUnspent, deaths,
                minutesWithoutLastHit(playing), items, wholeMatch, at10 == null ? null : at10.lastHits(),
                at10 == null ? null : at10.denies());
    }

    /** O ponto mais perto do segundo pedido, até {@link #AT_10_SLACK} segundos de distância; nulo se não houver. */
    private static Sample at(List<Sample> playing, int clock) {
        Sample best = null;
        for (Sample s : playing) {
            int distance = Math.abs(s.clock() - clock);
            if (distance <= AT_10_SLACK && (best == null || distance < Math.abs(best.clock() - clock))) {
                best = s;
            }
        }
        return best;
    }

    /** Ouro médio na mão (vivo) e last hits por minuto em cada fase. */
    private static List<GsiPhase> phases(List<Sample> playing) {
        List<GsiPhase> phases = new ArrayList<>();
        int end = playing.get(playing.size() - 1).clock();
        for (int i = 0; i <= PHASE_LIMITS_MIN.length; i++) {
            int from = i == 0 ? 0 : PHASE_LIMITS_MIN[i - 1] * 60;
            int to = i == PHASE_LIMITS_MIN.length ? Integer.MAX_VALUE : PHASE_LIMITS_MIN[i] * 60;
            if (from >= end) {
                break;
            }
            List<Sample> in = playing.stream().filter(s -> s.clock() >= from && s.clock() < to).toList();
            List<Sample> alive = in.stream().filter(Sample::alive).toList();
            if (in.isEmpty()) {
                continue;
            }
            // A fase termina no primeiro ponto da fase seguinte, para não perder o último segundo.
            Sample last = playing.stream().filter(s -> s.clock() >= to).findFirst()
                    .orElse(in.get(in.size() - 1));
            double minutes = (last.clock() - in.get(0).clock()) / 60.0;
            int lastHits = last.lastHits() - in.get(0).lastHits();
            phases.add(new GsiPhase(phaseLabel(i),
                    alive.isEmpty() ? 0 : alive.stream().mapToInt(Sample::gold).average().orElse(0),
                    alive.isEmpty() ? 0 : alive.stream().mapToInt(Sample::gold).max().orElse(0),
                    minutes <= 0 ? 0 : lastHits / minutes));
        }
        return phases;
    }

    static String phaseLabel(int index) {
        if (index == 0) {
            return "0 a 10 min";
        }
        if (index == PHASE_LIMITS_MIN.length) {
            return PHASE_LIMITS_MIN[index - 1] + " min ou mais";
        }
        return PHASE_LIMITS_MIN[index - 1] + " a " + PHASE_LIMITS_MIN[index] + " min";
    }

    private static GsiDeath death(Sample dead, Sample before, Side side) {
        boolean buyback = before.buybackCooldown() == 0 && before.gold() >= before.buybackCost()
                && before.buybackCost() > 0;
        return new GsiDeath(dead.clock(), region(before.x(), before.y(), side), before.gold(), buyback,
                before.buybackCost(), dead.respawnSeconds(), before.smoked());
    }

    /**
     * Região aproximada do mapa pela posição (de -8000 a 8000, Radiant embaixo à esquerda). O rio corta o mapa
     * na diagonal; as rotas correm pelas bordas e pela diagonal do meio.
     */
    static String region(int x, int y, Side side) {
        boolean radiantHalf = x + y < 0;
        if (x < -5000 && y < -4500) {
            return side == Side.RADIANT ? "sua base" : "base inimiga";
        }
        if (x > 4500 && y > 4000) {
            return side == Side.DIRE ? "sua base" : "base inimiga";
        }
        if (Math.abs(x - y) < 1300) {
            return "rota do meio";
        }
        if (x < -5300 || y > 5300) {
            return "rota de cima";
        }
        if (y < -5300 || x > 5300) {
            return "rota de baixo";
        }
        if (Math.abs(x + y) < 1200) {
            return "rio";
        }
        boolean yourHalf = (side == Side.RADIANT) == radiantHalf;
        return yourHalf ? "selva do seu lado" : "selva inimiga";
    }

    /** Minutos inteiros a partir do 10º em que esteve vivo o tempo todo e não fez nenhum last hit. */
    private static int minutesWithoutLastHit(List<Sample> playing) {
        int end = playing.get(playing.size() - 1).clock() / 60;
        int count = 0;
        for (int minute = FARM_FROM_MINUTE; minute < end; minute++) {
            int from = minute * 60;
            int to = from + 60;
            List<Sample> in = playing.stream().filter(s -> s.clock() >= from && s.clock() <= to).toList();
            if (in.size() < 2 || in.stream().anyMatch(s -> s.clock() < to && !s.alive())) {
                continue;
            }
            if (in.get(in.size() - 1).lastHits() == in.get(0).lastHits()) {
                count++;
            }
        }
        return count;
    }
}
