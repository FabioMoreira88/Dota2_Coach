package com.dota2coach.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cobrança pela Stripe ({@code dota2coach.stripe.*}). Sem a chave secreta, a cobrança fica desligada e o app segue
 * só com o plano Grátis e o Pro dado à mão.
 *
 * @param secretKey chave secreta da API (sk_test_... ou sk_live_...), só no .env
 * @param webhookSecret segredo que assina os avisos da Stripe (whsec_...), só no .env
 * @param apiUrl endereço da API da Stripe
 * @param precoProMensal id do preço do Pro mensal (price_...)
 * @param precoProAnual id do preço do Pro anual
 * @param precoFundador id do preço do Fundador; vazio enquanto não houver
 * @param toleranciaSegundos idade máxima de um aviso, contra quem repete um aviso antigo
 */
@ConfigurationProperties(prefix = "dota2coach.stripe")
public record StripeProperties(
        String secretKey,
        String webhookSecret,
        String apiUrl,
        String precoProMensal,
        String precoProAnual,
        String precoFundador,
        Long toleranciaSegundos) {

    public StripeProperties {
        secretKey = blankToEmpty(secretKey);
        webhookSecret = blankToEmpty(webhookSecret);
        apiUrl = apiUrl == null || apiUrl.isBlank() ? "https://api.stripe.com" : apiUrl;
        precoProMensal = blankToEmpty(precoProMensal);
        precoProAnual = blankToEmpty(precoProAnual);
        precoFundador = blankToEmpty(precoFundador);
        if (toleranciaSegundos == null || toleranciaSegundos <= 0) {
            toleranciaSegundos = 300L;
        }
    }

    /** Se a cobrança está ligada: chave, segredo do aviso e o preço mensal configurados. */
    public boolean ligada() {
        return !secretKey.isEmpty() && !webhookSecret.isEmpty() && !precoProMensal.isEmpty();
    }

    private static String blankToEmpty(String value) {
        return value == null ? "" : value.strip();
    }
}
