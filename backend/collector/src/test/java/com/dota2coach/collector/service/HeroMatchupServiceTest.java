package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.client.stratz.StratzClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.game.HeroMatchupsView;
import com.dota2coach.core.model.game.HeroMatchupsView.Pair;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HeroMatchupServiceTest {

    private static final String OPENDOTA = "https://api.opendota.test/api";
    private static final String STRATZ = "https://api.stratz.test/graphql";
    private static final String MATCHUPS = """
            [{"hero_id":1,"games_played":1000,"wins":600},{"hero_id":2,"games_played":1000,"wins":400},
             {"hero_id":3,"games_played":500,"wins":250},{"hero_id":4,"games_played":20,"wins":20},
             {"hero_id":null,"games_played":5,"wins":5}]""";

    private MockRestServiceServer openDotaServer;
    private MockRestServiceServer stratzServer;
    private OpenDotaClient openDota;
    private StratzClient stratz;

    @BeforeEach
    void setUp() {
        RestClient.Builder od = RestClient.builder().baseUrl(OPENDOTA);
        openDotaServer = MockRestServiceServer.bindTo(od).build();
        OpenDotaProperties props = new OpenDotaProperties(OPENDOTA, "", 6000, 1, null, null, null, null);
        openDota = new OpenDotaClient(od.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        RestClient.Builder st = RestClient.builder().baseUrl(STRATZ);
        stratzServer = MockRestServiceServer.bindTo(st).build();
        stratz = new StratzClient(st.build(), new RequestRateLimiter(6000, () -> 0L, d -> { }));
    }

    private HeroMatchupService service(StratzClient client) {
        return new HeroMatchupService(openDota, client, Caffeine.newBuilder().<Integer, HeroMatchupsView>build());
    }

    @Test
    void adversariosSemOsParesComPoucasPartidas() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/heroes/14/matchups"))
                .andRespond(withSuccess(MATCHUPS, MediaType.APPLICATION_JSON));
        HeroMatchupService service = service(null);

        HeroMatchupsView view = service.matchups(14);
        service.matchups(14);

        assertThat(view.heroWinRate()).isCloseTo(1270 / 2520.0, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(view.strongAgainst()).extracting(Pair::id).containsExactly(1, 3, 2);
        assertThat(view.weakAgainst()).extracting(Pair::id).containsExactly(2, 3, 1);
        assertThat(view.bestAllies()).isEmpty();
        assertThat(view.bestItems()).isEmpty();
        openDotaServer.verify();
    }

    @Test
    void comAStratzTrazAliadosEItens() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/heroes/14/matchups"))
                .andRespond(withSuccess(MATCHUPS, MediaType.APPLICATION_JSON));
        stratzServer.expect(once(), requestTo(STRATZ)).andExpect(content().string(containsString("matchUp")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{"matchUp":[{"heroId":14,"with":[
                          {"heroId2":5,"matchCount":400,"winCount":240},{"heroId2":8,"matchCount":300,"winCount":120},
                          {"heroId2":9,"matchCount":10,"winCount":10}]}]}}}""", MediaType.APPLICATION_JSON));
        stratzServer.expect(once(), requestTo(STRATZ)).andExpect(content().string(containsString("itemFullPurchase")))
                .andRespond(withSuccess("""
                        {"data":{"heroStats":{"itemFullPurchase":[
                          {"itemId":116,"matchCount":500,"winCount":300},{"itemId":1,"matchCount":400,"winCount":160},
                          {"itemId":44,"matchCount":10,"winCount":10}]}}}""", MediaType.APPLICATION_JSON));

        HeroMatchupsView view = service(stratz).matchups(14);

        assertThat(view.bestAllies()).extracting(Pair::id).containsExactly(5, 8);
        assertThat(view.bestItems()).extracting(Pair::id).containsExactly(116, 1);
        assertThat(view.worstItems()).extracting(Pair::id).containsExactly(1, 116);
        stratzServer.verify();
    }

    @Test
    void stratzForaDoArNaoDerrubaOsAdversarios() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/heroes/14/matchups"))
                .andRespond(withSuccess(MATCHUPS, MediaType.APPLICATION_JSON));
        stratzServer.expect(once(), requestTo(STRATZ))
                .andRespond(withSuccess("{\"errors\":[{\"message\":\"limite\"}]}", MediaType.APPLICATION_JSON));

        HeroMatchupsView view = service(stratz).matchups(14);

        assertThat(view.strongAgainst()).isNotEmpty();
        assertThat(view.bestAllies()).isEmpty();
    }

    @Test
    void paresConfiaveis() {
        assertThat(HeroMatchupService.reliable(List.of(new Pair(1, 1000, 0.5), new Pair(2, 99, 1),
                new Pair(3, 100, 0.2)))).extracting(Pair::id).containsExactly(1, 3);
    }
}
