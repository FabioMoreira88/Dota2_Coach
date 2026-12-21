package com.dota2coach.collector.client.stratz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.stratz.StratzClient.PositionItems;
import com.dota2coach.collector.client.stratz.StratzClient.Purchase;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class StratzClientTest {

    private static final String URL = "https://api.stratz.test/graphql";

    private MockRestServiceServer server;
    private StratzClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new StratzClient(builder.build(), new RequestRateLimiter(6000, () -> 0L, d -> { }));
    }

    @Test
    void somaAsPartidasDeCadaPosicao() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("POSITION_5")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{"p1":[{"matchCount":10},{"matchCount":5}],"p2":[{"matchCount":900}],
                         "p3":[],"p4":[{"matchCount":3}],"p5":[]}}}""", MediaType.APPLICATION_JSON));

        assertThat(client.positionMatches(35)).isEqualTo(Map.of(1, 15, 2, 900, 3, 0, 4, 3, 5, 0));
    }

    @Test
    void leItensIniciaisSemOsDadosEComprasPorMinuto() {
        server.expect(requestTo(URL))
                .andExpect(content().string(containsString("POSITION_2")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{
                          "stats":[{"matchCount":400},{"matchCount":100}],
                          "itemStartingPurchase":[{"itemId":44,"wasGiven":false,"matchCount":300},
                                                  {"itemId":16,"wasGiven":true,"matchCount":50}],
                          "itemFullPurchase":[{"itemId":36,"time":8,"matchCount":200},
                                              {"itemId":116,"time":27,"matchCount":120}]}}}""",
                        MediaType.APPLICATION_JSON));

        PositionItems items = client.positionItems(35, 2);

        assertThat(items.matches()).isEqualTo(500);
        assertThat(items.starting()).containsExactly(new Purchase(44, null, 300));
        assertThat(items.purchases()).containsExactly(new Purchase(36, 8, 200), new Purchase(116, 27, 120));
    }

    @Test
    void aliadosSomamAsLinhasDeCadaHeroi() {
        server.expect(requestTo(URL)).andExpect(content().string(containsString("matchUp")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{"matchUp":[{"heroId":14,"with":[
                          {"heroId2":5,"matchCount":100,"winCount":60},
                          {"heroId2":5,"matchCount":20,"winCount":10},
                          {"heroId2":8,"matchCount":50,"winCount":20}]}]}}}""", MediaType.APPLICATION_JSON));

        assertThat(client.allies(14)).containsExactly(
                new StratzClient.Tally(5, 120, 70), new StratzClient.Tally(8, 50, 20));
    }

    @Test
    void vitoriaPorItemSomandoOsMinutos() {
        server.expect(requestTo(URL)).andExpect(content().string(containsString("itemFullPurchase")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{"itemFullPurchase":[
                          {"itemId":116,"matchCount":300,"winCount":180},
                          {"itemId":116,"matchCount":100,"winCount":40},
                          {"itemId":0,"matchCount":5,"winCount":5}]}}}""", MediaType.APPLICATION_JSON));

        assertThat(client.itemWins(14)).containsExactly(new StratzClient.Tally(116, 400, 220));
    }

    @Test
    void erroDoGraphqlViraServicoIndisponivel() {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"errors\":[{\"message\":\"token inválido\"}]}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.positionMatches(35))
                .isInstanceOf(ExternalServiceUnavailableException.class)
                .hasRootCauseMessage("token inválido");
    }
}
