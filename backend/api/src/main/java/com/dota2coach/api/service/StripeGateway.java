package com.dota2coach.api.service;

import com.fasterxml.jackson.databind.JsonNode;

/** O que o app pede à Stripe. Fica atrás de uma interface para os testes não chamarem a Stripe de verdade. */
public interface StripeGateway {

    /**
     * Abre uma página de pagamento da Stripe para uma assinatura.
     *
     * @param precoId preço da assinatura (price_...)
     * @param accountId conta Steam de quem assina; volta nos avisos da Stripe
     * @param clienteId cliente que já existe na Stripe, ou null para a Stripe criar um
     * @param origem código do link de indicação ou campanha, ou null; volta nos avisos da Stripe
     * @return endereço da página de pagamento
     */
    String criarCheckout(String precoId, long accountId, String clienteId, String sucessoUrl, String cancelarUrl,
            String origem);

    /** Abre o portal onde o jogador troca o cartão, vê as faturas e cancela a renovação. */
    String criarPortal(String clienteId, String voltarUrl);

    /** A assinatura como está agora na Stripe. */
    JsonNode buscarAssinatura(String assinaturaId);

    /** Cancela a assinatura na hora, sem esperar o fim do período (usado ao excluir a conta). */
    void cancelarAgora(String assinaturaId);

    /**
     * Devolve o último pagamento do cliente, inteiro.
     *
     * @return se havia um pagamento para devolver
     */
    boolean reembolsarUltimoPagamento(String clienteId);
}
