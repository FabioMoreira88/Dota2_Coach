package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.CurrentMeta;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MetaServiceTest {

    private static final String BASE = "https://api.opendota.test/api";

    private MockRestServiceServer server;
    private MetaService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new MetaService(client, Caffeine.newBuilder().<String, CurrentMeta>build());
    }

    @Test
    void numerosPorFaixaEProDoPatchAtualGuardadosEmCache() {
        server.expect(once(), requestTo(BASE + "/heroStats"))
                .andRespond(withSuccess(new ClassPathResource("opendota/hero-stats.json"), MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/constants/patch"))
                .andRespond(withSuccess(new ClassPathResource("opendota/patches.json"), MediaType.APPLICATION_JSON));

        CurrentMeta meta = service.current();
        service.current();

        server.verify();
        assertThat(meta.patch()).isEqualTo("7.40");
        assertThat(meta.patchDate()).isBeforeOrEqualTo(Instant.now());
        CurrentMeta.HeroStats sniper = meta.heroes().stream().filter(h -> h.heroId() == 35).findFirst().orElseThrow();
        assertThat(sniper.picks()).containsExactly(1000, 2000, 3000, 4000, 5000, 6000, 7000, 800);
        assertThat(sniper.wins().get(0)).isEqualTo(520);
        assertThat(sniper.proPick()).isEqualTo(12);
        assertThat(sniper.proWin()).isEqualTo(5);
        assertThat(sniper.proBan()).isEqualTo(30);
    }
}
