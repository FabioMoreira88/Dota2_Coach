package com.dota2coach.api.dto.response;

import java.util.List;

/**
 * Resumo público do jogador devolvido pela API.
 *
 * @param rankTier medalha atual: dezena é a medalha (1 Arauto a 8 Imortal), unidade as estrelas; null sem medalha
 * @param leaderboardRank posição no leaderboard, só para Imortal; null fora dele
 * @param dotaPlus se a conta tem Dota Plus
 */
public record PlayerSummaryResponse(
        String steamId64,
        long accountId,
        String personaName,
        String avatarUrl,
        Integer rankTier,
        Integer leaderboardRank,
        boolean dotaPlus,
        int wins,
        int losses,
        int totalMatches,
        double winRate,
        boolean publicMatchData,
        List<HeroStatsResponse> topHeroes) {

    /** Desempenho com um herói. */
    public record HeroStatsResponse(int heroId, int games, int wins, double winRate) {}
}
