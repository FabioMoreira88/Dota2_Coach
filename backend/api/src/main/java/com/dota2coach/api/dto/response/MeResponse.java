package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;

/**
 * Dados do jogador logado.
 *
 * @param profile resumo da OpenDota, ou null se a OpenDota ainda não conhece a conta
 * @param position posição principal que o jogador informou, ou null se ainda não escolheu
 */
public record MeResponse(String steamId64, long accountId, PlayerSummaryResponse profile, Position position) {}
