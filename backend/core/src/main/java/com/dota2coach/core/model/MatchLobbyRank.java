package com.dota2coach.core.model;

import java.time.Instant;

/**
 * Medalha média dos jogadores de uma partida ranqueada do jogador. O matchmaking junta jogadores de medalha
 * parecida, então ela acompanha de perto a medalha do próprio jogador naquela época.
 *
 * @param averageRank no formato rank_tier (dezena é a medalha, unidade as estrelas)
 */
public record MatchLobbyRank(Instant startedAt, int averageRank) {}
