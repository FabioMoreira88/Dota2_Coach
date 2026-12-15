package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.HeroItemBuild;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HeroItemsServiceTest {

    private static final String BASE = "https://api.opendota.test/api";

    private MockRestServiceServer server;
    private HeroItemsService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new HeroItemsService(client, Caffeine.newBuilder().<Integer, HeroItemBuild>build());
    }

    @Test
    void fasesNaOrdemDoJogoComOsMaisCompradosPrimeiro() {
        server.expect(once(), requestTo(BASE + "/heroes/35/itemPopularity"))
                .andRespond(withSuccess(new ClassPathResource("opendota/item-popularity.json"),
                        MediaType.APPLICATION_JSON));

        HeroItemBuild build = service.popular(35);
        service.popular(35);

        assertThat(build.phases()).extracting(HeroItemBuild.Phase::phase)
                .containsExactly("START", "EARLY", "MID", "LATE");
        assertThat(build.phases().get(2).items()).extracting(HeroItemBuild.ItemCount::itemId)
                .containsExactly(166, 236, 116);
        server.verify();
    }
}
