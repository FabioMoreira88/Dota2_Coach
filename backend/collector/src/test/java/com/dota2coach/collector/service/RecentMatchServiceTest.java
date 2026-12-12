package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.MatchRecord;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RecentMatchServiceTest {

    private static final String BASE = "https://api.opendota.test/api";
    private static final long ACCOUNT = 34839344L;

    private MockRestServiceServer server;
    private RecentMatchService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new RecentMatchService(client, Caffeine.newBuilder().<RecentMatchService.Page, List<MatchRecord>>build(),
                Caffeine.newBuilder().<String, Map<Integer, String>>build());
    }

    @Test
    void pedeSoAsUltimasPartidasEGuardaEmCache() {
        server.expect(once(), requestTo(allOf(
                        containsString(BASE + "/players/" + ACCOUNT + "/matches?"),
                        containsString("limit=" + RecentMatchService.LIMIT),
                        containsString("offset=0"),
                        containsString("project=match_id"))))
                .andRespond(withSuccess(new ClassPathResource("opendota/matches.json"), MediaType.APPLICATION_JSON));

        List<MatchRecord> first = service.recent(ACCOUNT);
        List<MatchRecord> second = service.recent(ACCOUNT);

        assertThat(first).hasSize(3).isSameAs(second);
        assertThat(first.get(0).matchId()).isEqualTo(9083198111L);
        server.verify();
    }

    @Test
    void paginaPulaAsPartidasDasPaginasAnteriores() {
        server.expect(once(), requestTo(allOf(
                        containsString("limit=" + RecentMatchService.LIMIT),
                        containsString("offset=" + 2 * RecentMatchService.LIMIT))))
                .andRespond(withSuccess(new ClassPathResource("opendota/matches.json"), MediaType.APPLICATION_JSON));

        assertThat(service.recent(ACCOUNT, 2)).hasSize(3);
        server.verify();
    }

    @Test
    void paginaForaDoIntervaloERecusada() {
        assertThatThrownBy(() -> service.recent(ACCOUNT, -1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recent(ACCOUNT, RecentMatchService.MAX_PAGE + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nomesDosHeroisPeloId() {
        server.expect(once(), requestTo(BASE + "/constants/heroes"))
                .andRespond(withSuccess(new ClassPathResource("opendota/constants-heroes.json"),
                        MediaType.APPLICATION_JSON));

        Map<Integer, String> names = service.heroNames();
        service.heroNames();

        assertThat(names).isNotEmpty();
        server.verify();
    }
}
