package com.dota2coach.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Avisos para o celular da administração pelo Telegram ({@code dota2coach.avisos.*}). Sem o token e o chat, ninguém é
 * avisado.
 *
 * @param telegramToken token do robô, dado pelo @BotFather; fica só no .env do servidor
 * @param telegramChatId conversa que recebe os avisos (a sua com o robô)
 * @param telegramApi endereço da API do Telegram; muda só nos testes
 */
@ConfigurationProperties(prefix = "dota2coach.avisos")
public record AvisosProperties(String telegramToken, String telegramChatId, String telegramApi) {

    public AvisosProperties {
        telegramToken = telegramToken == null ? "" : telegramToken.strip();
        telegramChatId = telegramChatId == null ? "" : telegramChatId.strip();
        telegramApi = telegramApi == null || telegramApi.isBlank() ? "https://api.telegram.org" : telegramApi.strip();
    }

    public boolean ligado() {
        return !telegramToken.isEmpty() && !telegramChatId.isEmpty();
    }
}
