package com.dota2coach.api.dto.response;

import java.time.Instant;

/**
 * Código para o jogador digitar no site.
 *
 * @param pairingId segredo do app para perguntar pelo resultado; não é mostrado ao jogador
 * @param code código de 6 letras e números que o app mostra
 */
public record PairingStartedResponse(String pairingId, String code, Instant expiresAt) {}
