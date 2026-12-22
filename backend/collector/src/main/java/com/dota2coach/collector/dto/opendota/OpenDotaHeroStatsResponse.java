package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Item de GET /heroStats. A OpenDota envia as escolhas e vitórias por faixa de medalha em chaves
 * numeradas ({@code "1_pick"}, {@code "1_win"} ... {@code "8_pick"}, {@code "8_win"}).
 *
 * @param bracketPicks escolhas por faixa (1 = Arauto ... 8 = Imortal)
 * @param bracketWins vitórias por faixa
 * @param proBan banimentos nos jogos profissionais
 * @param pubPickTrend escolhas nas partidas públicas, um valor por dia dos últimos dias (o último ainda em andamento)
 * @param pubWinTrend vitórias nas partidas públicas, nos mesmos dias
 */
public record OpenDotaHeroStatsResponse(
        int id,
        Map<Integer, Integer> bracketPicks,
        Map<Integer, Integer> bracketWins,
        int proPick,
        int proWin,
        int proBan,
        List<Integer> pubPickTrend,
        List<Integer> pubWinTrend) {

    static final int BRACKETS = 8;

    public OpenDotaHeroStatsResponse {
        bracketPicks = Map.copyOf(bracketPicks);
        bracketWins = Map.copyOf(bracketWins);
        pubPickTrend = pubPickTrend == null ? List.of() : List.copyOf(pubPickTrend);
        pubWinTrend = pubWinTrend == null ? List.of() : List.copyOf(pubWinTrend);
    }

    public OpenDotaHeroStatsResponse(int id, Map<Integer, Integer> bracketPicks, Map<Integer, Integer> bracketWins,
            int proPick, int proWin, int proBan) {
        this(id, bracketPicks, bracketWins, proPick, proWin, proBan, List.of(), List.of());
    }

    @JsonCreator
    static OpenDotaHeroStatsResponse fromJson(Map<String, Object> json) {
        Map<Integer, Integer> picks = new HashMap<>();
        Map<Integer, Integer> wins = new HashMap<>();
        for (int bracket = 1; bracket <= BRACKETS; bracket++) {
            picks.put(bracket, intValue(json.get(bracket + "_pick")));
            wins.put(bracket, intValue(json.get(bracket + "_win")));
        }
        return new OpenDotaHeroStatsResponse(
                intValue(json.get("id")), picks, wins, intValue(json.get("pro_pick")), intValue(json.get("pro_win")),
                intValue(json.get("pro_ban")), intList(json.get("pub_pick_trend")), intList(json.get("pub_win_trend")));
    }

    private static List<Integer> intList(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(OpenDotaHeroStatsResponse::intValue).toList();
        }
        return List.of();
    }

    private static int intValue(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            return Integer.parseInt(text.trim());
        }
        return 0;
    }
}
