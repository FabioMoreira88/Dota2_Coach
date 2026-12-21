package com.dota2coach.collector.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuração do datafeed público da Valve ({@code dota2coach.valve.*}), a mesma fonte da página oficial de heróis,
 * com os textos em português.
 *
 * @param baseUrl endereço do datafeed
 * @param language idioma dos textos ("brazilian" é o português do Brasil)
 */
@ConfigurationProperties(prefix = "dota2coach.valve")
public record ValveProperties(String baseUrl, String language, Duration connectTimeout, Duration readTimeout) {

    public ValveProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://www.dota2.com/datafeed";
        }
        if (language == null || language.isBlank()) {
            language = "brazilian";
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(5);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(20);
        }
    }
}
