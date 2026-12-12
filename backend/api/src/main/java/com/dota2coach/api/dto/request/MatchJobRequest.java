package com.dota2coach.api.dto.request;

import com.dota2coach.core.enums.Position;

/**
 * Pedido de análise de uma partida. {@code position} é a que o jogador informa para esta partida; sem ela, vale a
 * posição principal. {@code comment} chama a IA paga.
 */
public record MatchJobRequest(Position position, boolean comment) {}
