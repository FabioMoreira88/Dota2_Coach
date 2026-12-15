package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.GameConstant;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GameConstantsServiceTest {

    private static final String BASE = "https://api.opendota.test/api";

    private MockRestServiceServer server;
    private GameConstantsService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new GameConstantsService(client, Caffeine.newBuilder().<String, List<GameConstant>>build());
    }

    @Test
    void heroisComAChaveSemPrefixoEmCache() {
        server.expect(once(), requestTo(BASE + "/constants/heroes"))
                .andRespond(withSuccess(new ClassPathResource("opendota/constants-heroes.json"),
                        MediaType.APPLICATION_JSON));

        List<GameConstant> heroes = service.heroes();
        service.heroes();

        assertThat(heroes).isNotEmpty().isSortedAccordingTo((a, b) -> Integer.compare(a.id(), b.id()));
        assertThat(heroes).allSatisfy(h -> assertThat(h.key()).doesNotStartWith("npc_dota_hero_"));
        server.verify();
    }

    @Test
    void itensComAChaveInterna() {
        server.expect(once(), requestTo(BASE + "/constants/items"))
                .andRespond(withSuccess(new ClassPathResource("opendota/constants-items.json"),
                        MediaType.APPLICATION_JSON));

        assertThat(service.items()).contains(new GameConstant(1, "blink", "Blink Dagger"));
        server.verify();
    }
}
