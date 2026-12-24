package com.dota2coach.api.service;

import static org.springframework.test.web.client.ExpectedCount.never;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.api.config.AvisosProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;
import org.springframework.web.client.RestClient;

class AvisosTelegramTest {

    private static final String API = "https://telegram.teste";

    @Test
    void mandaParaAConversaDaAdministracaoEFalhaNaoQuebraNada() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        Avisos avisos = new AvisosTelegram(builder, new AvisosProperties("123:abc", "42", API), Runnable::run);

        server.expect(requestTo(API + "/bot123:abc/sendMessage"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"chat_id\":\"42\",\"text\":\"💰 Nova assinatura\"}"))
                .andRespond(withSuccess());
        server.expect(requestTo(API + "/bot123:abc/sendMessage")).andRespond(withServerError());

        avisos.enviar("💰 Nova assinatura");
        avisos.enviar("outro");
        server.verify();
    }

    @Test
    void esperaATransacaoDarCerto() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        Avisos avisos = new AvisosTelegram(builder, new AvisosProperties("123:abc", "42", API), Runnable::run);

        TransactionSynchronizationManager.initSynchronization();
        try {
            avisos.enviar("depois do commit");
            server.verify(); // nada saiu ainda
            server.expect(requestTo(API + "/bot123:abc/sendMessage")).andRespond(withSuccess());
            TransactionSynchronizationUtils.invokeAfterCommit(TransactionSynchronizationManager.getSynchronizations());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        server.verify();
    }

    @Test
    void semTokenNaoMandaNada() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(never(), requestTo(API + "/bot/sendMessage"));
        new AvisosTelegram(builder, new AvisosProperties("", "42", API), Runnable::run).enviar("x");
        server.verify();
    }
}
