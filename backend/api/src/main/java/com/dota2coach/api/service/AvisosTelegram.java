package com.dota2coach.api.service;

import com.dota2coach.api.config.AvisosProperties;
import java.util.Map;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;

/** Avisos pela API de robôs do Telegram (sendMessage). */
public class AvisosTelegram implements Avisos {

    private static final Logger log = LoggerFactory.getLogger(AvisosTelegram.class);

    private final RestClient http;
    private final AvisosProperties properties;
    private final Executor executor;

    public AvisosTelegram(RestClient.Builder builder, AvisosProperties properties, Executor executor) {
        this.http = builder.baseUrl(properties.telegramApi()).build();
        this.properties = properties;
        this.executor = executor;
    }

    @Override
    public void enviar(String texto) {
        if (!properties.ligado()) {
            log.debug("Aviso não mandado (Telegram desligado): {}", texto);
            return;
        }
        Runnable mandar = () -> executor.execute(() -> mandar(texto));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    mandar.run();
                }
            });
        } else {
            mandar.run();
        }
    }

    private void mandar(String texto) {
        try {
            // O token vai literal: como variável de URI, o ":" dele viraria %3A.
            http.post().uri("/bot" + properties.telegramToken() + "/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", properties.telegramChatId(), "text", texto,
                            "disable_web_page_preview", true))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            // Sem o token na mensagem: a URL da exceção do RestClient pode trazê-lo.
            log.warn("Aviso pelo Telegram falhou ({}).", e.getClass().getSimpleName());
        }
    }
}
