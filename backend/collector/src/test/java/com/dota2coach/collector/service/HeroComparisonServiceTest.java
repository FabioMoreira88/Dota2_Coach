package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.HeroBenchmark;
import com.dota2coach.core.model.game.HeroComparison;
import com.dota2coach.core.model.game.HeroComparison.Metric;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HeroComparisonServiceTest {

    private static final String BASE = "https://api.opendota.test/api";
    private static final long ACCOUNT = 34839344L;
    private static final String MATCHES = """
            [{"match_id":1,"player_slot":0,"radiant_win":true,"duration":1800,"game_mode":22,"lobby_type":7,
              "hero_id":35,"start_time":1700000000,"kills":5,"deaths":3,"assists":7,"leaver_status":0,
              "party_size":1,"gold_per_min":500,"xp_per_min":600,"last_hits":120,"hero_damage":20000},
             {"match_id":2,"player_slot":128,"radiant_win":true,"duration":1800,"game_mode":22,"lobby_type":7,
              "hero_id":35,"start_time":1700005000,"kills":2,"deaths":3,"assists":4,"leaver_status":0,
              "party_size":1,"gold_per_min":540,"xp_per_min":600,"last_hits":60,"hero_damage":10000}]""";

    private MockRestServiceServer server;
    private HeroComparisonService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new HeroComparisonService(client, Caffeine.newBuilder().<Integer, HeroBenchmark>build(),
                Caffeine.newBuilder().<HeroComparisonService.Key, HeroComparison>build());
    }

    @Test
    void comparaAsPartidasDoJogadorComOsPercentisDoHeroi() {
        server.expect(once(), requestTo(Matchers.startsWith(
                        BASE + "/players/" + ACCOUNT + "/matches?hero_id=35&limit=" + HeroComparisonService.GAMES)))
                .andRespond(withSuccess(MATCHES, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/benchmarks?hero_id=35"))
                .andRespond(withSuccess(new ClassPathResource("opendota/benchmarks.json"), MediaType.APPLICATION_JSON));

        HeroComparison c = service.compare(ACCOUNT, 35);
        service.compare(ACCOUNT, 35);

        assertThat(c.games()).isEqualTo(2);
        assertThat(c.metrics()).extracting(Metric::key)
                .containsExactly("gold_per_min", "xp_per_min", "last_hits_per_min", "deaths_per_min");
        Metric gold = c.metrics().getFirst();
        assertThat(gold.yours()).isEqualTo(520.0);
        assertThat(gold.percentile()).isEqualTo(0.5, within(1e-9));
        assertThat(gold.curve()).hasSize(3);
        Metric lastHits = c.metrics().get(2);
        assertThat(lastHits.yours()).isEqualTo(3.0, within(1e-9));
        assertThat(lastHits.percentile()).isBetween(0.1, 0.2);
        Metric deaths = c.metrics().get(3);
        assertThat(deaths.higherIsBetter()).isFalse();
        assertThat(deaths.percentile()).isEqualTo(1.0);
        server.verify();
    }

    @Test
    void semPartidasNoHeroiNaoBuscaOsPercentis() {
        server.expect(once(), requestTo(Matchers.startsWith(BASE + "/players/" + ACCOUNT + "/matches?hero_id=1&")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        HeroComparison c = service.compare(ACCOUNT, 1);

        assertThat(c.games()).isZero();
        assertThat(c.metrics()).isEmpty();
        server.verify();
    }
}
