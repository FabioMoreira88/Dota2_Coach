package com.dota2coach.collector.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do cliente STRATZ ({@code dota2coach.stratz.*}). Sem token, o app não chama a STRATZ e mostra só
 * os dados da OpenDota.
 *
 * @param baseUrl endereço da API GraphQL
 * @param token token gratuito da conta na STRATZ (fica só no backend, lido do .env)
 * @param requestsPerMinute limite de chamadas por minuto respeitado pelo cliente (o plano grátis aceita 250)
 */
@ConfigurationProperties(prefix = "dota2coach.stratz")
public record StratzProperties(
        String baseUrl, String token, int requestsPerMinute, Duration connectTimeout, Duration readTimeout) {

    public StratzProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.stratz.com/graphql";
        }
        if (requestsPerMinute <= 0) {
            requestsPerMinute = 60;
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(5);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(30);
        }
    }

    public boolean hasToken() {
        return token != null && !token.isBlank();
    }
}
