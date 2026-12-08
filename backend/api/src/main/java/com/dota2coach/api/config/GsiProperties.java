package com.dota2coach.api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Gravador do Game State Integration ({@code dota2coach.gsi.*}). Só liga com {@code enabled=true} (perfil
 * {@code gsi}).
 *
 * @param token o mesmo valor do bloco auth do arquivo de configuração do GSI no Dota ({@code GSI_TOKEN} no .env)
 * @param accountId account id de 32 bits do jogador: só as partidas dele são gravadas
 * @param output pasta das gravações, relativa à pasta backend/api
 * @param idleTimeout sem mensagens por esse tempo, a gravação da partida é fechada
 */
@ConfigurationProperties(prefix = "dota2coach.gsi")
public record GsiProperties(boolean enabled, String token, Long accountId, String output, Duration idleTimeout) {

    public static final String DEFAULT_OUTPUT = "../../gsi";

    public GsiProperties {
        if (output == null || output.isBlank()) {
            output = DEFAULT_OUTPUT;
        }
        if (idleTimeout == null) {
            idleTimeout = Duration.ofMinutes(10);
        }
    }
}
