package com.dota2coach.core.model;

/**
 * Partidas recentes do jogador com um herói do lado adversário ou do lado dele, jogando ele qualquer herói.
 *
 * @param againstGames partidas em que o herói estava no time adversário
 * @param againstWins vitórias do jogador nessas partidas
 * @param withGames partidas em que o herói estava no time do jogador (sem contar o próprio jogador)
 * @param withWins vitórias do jogador nessas partidas
 */
public record HeroVersus(int heroId, int againstGames, int againstWins, int withGames, int withWins) {}
