package com.dota2coach.api.dto.response;

import java.time.Instant;

/**
 * Um herói que o jogador já jogou.
 *
 * @param heroName nome do herói, ou null se a OpenDota não conhece o id
 * @param winRate vitórias / partidas, de 0 a 1
 * @param lastPlayed última partida com o herói, ou null
 * @param percentRank fração (0 a 1) dos jogadores do herói que o jogador supera no ranking da OpenDota, ou null
 * @param analyzed quantas partidas com o herói já têm análise no app
 */
public record MyHeroResponse(
        int heroId,
        String heroName,
        int games,
        int wins,
        double winRate,
        Instant lastPlayed,
        Double percentRank,
        int analyzed) {}
