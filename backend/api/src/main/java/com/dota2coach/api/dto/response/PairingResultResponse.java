package com.dota2coach.api.dto.response;

/**
 * Resultado do pareamento para o app.
 *
 * @param status PENDING (ninguém confirmou ainda), PAIRED (o token vem junto, uma vez só) ou EXPIRED
 * @param token token do app, só com PAIRED
 * @param accountId conta conectada, só com PAIRED
 */
public record PairingResultResponse(String status, String token, Long accountId) {}
