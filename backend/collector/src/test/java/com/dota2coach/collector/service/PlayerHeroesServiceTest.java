package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.PlayerHero;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PlayerHeroesServiceTest {

    private static final String BASE = "https://api.opendota.test/api";
    private static final long ACCOUNT = 34839344L;

    private MockRestServiceServer server;
    private PlayerHeroesService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new PlayerHeroesService(client, Caffeine.newBuilder().<Long, List<PlayerHero>>build());
    }

    @Test
    void juntaPartidasComORankingEGuardaEmCache() {
        server.expect(once(), requestTo(BASE + "/players/" + ACCOUNT + "/rankings"))
                .andRespond(withSuccess(new ClassPathResource("opendota/rankings.json"), MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/players/" + ACCOUNT + "/heroes"))
                .andRespond(withSuccess(new ClassPathResource("opendota/heroes.json"), MediaType.APPLICATION_JSON));

        List<PlayerHero> heroes = service.heroes(ACCOUNT);
        service.heroes(ACCOUNT);

        assertThat(heroes).isNotEmpty().allSatisfy(h -> assertThat(h.games()).isPositive());
        assertThat(heroes).isSortedAccordingTo((a, b) -> Integer.compare(b.games(), a.games()));
        PlayerHero first = heroes.get(0);
        assertThat(first.heroId()).isEqualTo(14);
        assertThat(first.wins()).isEqualTo(621);
        assertThat(first.percentRank()).isEqualTo(0.9312);
        assertThat(first.lastPlayed()).isEqualTo(Instant.ofEpochSecond(1793997010L));
        assertThat(heroes.get(1).percentRank()).as("hero_id em texto").isEqualTo(0.71);
        assertThat(heroes.get(2).percentRank()).isNull();
        server.verify();
    }
}
