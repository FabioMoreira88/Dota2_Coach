package com.dota2coach.api.dto.response;

/**
 * Números da caixa de entrada do Fale conosco.
 *
 * @param novas mensagens sem resposta
 * @param atrasadas mensagens sem resposta há mais de 5 dias (o prazo da lei)
 */
public record CaixaResponse(long novas, long atrasadas) {}
