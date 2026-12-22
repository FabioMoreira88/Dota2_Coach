package com.dota2coach.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Limite de requisições à API por minuto ({@code dota2coach.limites.*}).
 *
 * @param enabled liga ou desliga o limite
 * @param porConta requisições por minuto de cada conta logada
 * @param porIp requisições por minuto de cada IP sem login
 * @param loginPorIp tentativas de login por minuto de cada IP
 */
@ConfigurationProperties(prefix = "dota2coach.limites")
public record RateLimitProperties(Boolean enabled, Integer porConta, Integer porIp, Integer loginPorIp) {

    public RateLimitProperties {
        if (enabled == null) {
            enabled = true;
        }
        if (porConta == null || porConta < 1) {
            porConta = 240;
        }
        if (porIp == null || porIp < 1) {
            porIp = 120;
        }
        if (loginPorIp == null || loginPorIp < 1) {
            loginPorIp = 20;
        }
    }
}
