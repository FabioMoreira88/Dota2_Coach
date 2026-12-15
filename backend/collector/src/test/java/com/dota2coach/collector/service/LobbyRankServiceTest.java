package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.MatchLobbyRank;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class LobbyRankServiceTest {

    private static final String BASE = "https://api.opendota.test/api";

    private MockRestServiceServer server;
    private LobbyRankService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props = new OpenDotaProperties(BASE, "", 6000, 1, null, null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new LobbyRankService(client, Caffeine.newBuilder().<Long, List<MatchLobbyRank>>build());
    }

    @Test
    void soPartidasComMedalhaMediaDaMaisAntigaParaAMaisRecenteEmCache() {
        server.expect(once(),
                requestTo(BASE + "/players/34839344/matches?lobby_type=7&project=start_time&project=average_rank"))
                .andRespond(withSuccess("""
                        [{"start_time":1733000000,"average_rank":53},
                         {"start_time":1732000000,"average_rank":null},
                         {"start_time":1731000000,"average_rank":52}]""", MediaType.APPLICATION_JSON));

        List<MatchLobbyRank> matches = service.rankedMatches(34839344L);
        service.rankedMatches(34839344L);

        server.verify();
        assertThat(matches).containsExactly(
                new MatchLobbyRank(Instant.ofEpochSecond(1731000000), 52),
                new MatchLobbyRank(Instant.ofEpochSecond(1733000000), 53));
    }
}
