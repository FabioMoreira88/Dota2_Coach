package com.dota2coach.core.model;

import java.time.Instant;

/**
 * Desempenho do jogador com um herói em todas as partidas públicas.
 *
 * @param lastPlayed última partida com o herói, ou null
 * @param percentRank fração (0 a 1) dos jogadores do herói que o jogador supera no ranking da OpenDota, ou null
 */
public record PlayerHero(int heroId, int games, int wins, Instant lastPlayed, Double percentRank) {

    public double winRate() {
        return games == 0 ? 0.0 : (double) wins / games;
    }
}
