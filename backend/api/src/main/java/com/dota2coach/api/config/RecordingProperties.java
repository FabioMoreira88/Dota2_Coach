package com.dota2coach.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Página "Gravação da partida" ({@code dota2coach.gravacao.*}): o que o site precisa saber do gravador do GSI.
 *
 * @param token o mesmo {@code GSI_TOKEN} do gravador; vai só no arquivo de configuração que o jogador baixa
 * @param recorderHost onde o gravador escuta (o perfil {@code gsi} escuta só neste computador)
 * @param recorderPort porta do gravador
 */
@ConfigurationProperties(prefix = "dota2coach.gravacao")
public record RecordingProperties(String token, String recorderHost, Integer recorderPort) {

    public RecordingProperties {
        if (recorderHost == null || recorderHost.isBlank()) {
            recorderHost = "127.0.0.1";
        }
        if (recorderPort == null || recorderPort < 1) {
            recorderPort = 4000;
        }
    }

    public boolean configured() {
        return token != null && !token.isBlank();
    }
}
