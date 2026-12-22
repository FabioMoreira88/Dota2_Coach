package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.api.config.StripeProperties;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class StripeHttpGatewayTest {

    private static final String API = "https://stripe.teste";

    private MockRestServiceServer server;
    private StripeHttpGateway gateway;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        gateway = new StripeHttpGateway(builder,
                new StripeProperties("sk_test_x", "whsec", API, "price_m", null, null, null));
    }

    @Test
    void checkoutMandaAAssinaturaComAContaNosMetadados() {
        server.expect(requestTo(API + "/v1/checkout/sessions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer sk_test_x"))
                .andExpect(content().formDataContains(Map.of(
                        "mode", "subscription",
                        "line_items[0][price]", "price_m",
                        "line_items[0][quantity]", "1",
                        "client_reference_id", "34839344",
                        "subscription_data[metadata][account_id]", "34839344",
                        "customer", "cus_1",
                        "locale", "pt-BR",
                        "subscription_data[metadata][origem]", "twitch-fulano")))
                .andRespond(withSuccess("{\"id\":\"cs_1\",\"url\":\"https://checkout.stripe.com/cs_1\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(gateway.criarCheckout("price_m", 34839344L, "cus_1", "https://a/ok", "https://a", "twitch-fulano"))
                .isEqualTo("https://checkout.stripe.com/cs_1");
        server.verify();
    }

    @Test
    void falhaDaStripeViraMensagemParaOJogador() {
        server.expect(requestTo(API + "/v1/subscriptions/sub_1")).andRespond(withServerError());

        assertThatThrownBy(() -> gateway.buscarAssinatura("sub_1"))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(CobrancaException.Reason.PROVIDER_ERROR));
    }

    @Test
    void reembolsoDevolveAUltimaCobrancaPaga() {
        server.expect(requestTo(API + "/v1/charges?customer=cus_1&limit=1"))
                .andRespond(withSuccess("{\"data\":[{\"id\":\"ch_1\",\"paid\":true,\"refunded\":false}]}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/v1/refunds"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().formDataContains(Map.of("charge", "ch_1", "reason", "requested_by_customer")))
                .andRespond(withSuccess("{\"id\":\"re_1\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.reembolsarUltimoPagamento("cus_1")).isTrue();
        server.verify();
    }

    @Test
    void semCobrancaPagaNaoReembolsa() {
        server.expect(requestTo(API + "/v1/charges?customer=cus_1&limit=1"))
                .andRespond(withSuccess("{\"data\":[{\"id\":\"ch_1\",\"paid\":true,\"refunded\":true}]}",
                        MediaType.APPLICATION_JSON));

        assertThat(gateway.reembolsarUltimoPagamento("cus_1")).isFalse();
        server.verify();
    }
}
