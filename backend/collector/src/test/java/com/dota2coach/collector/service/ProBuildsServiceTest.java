package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.game.ProBuilds;
import com.dota2coach.core.model.game.ProBuilds.ItemTiming;
import com.dota2coach.core.model.game.ProBuilds.LevelPick;
import com.dota2coach.core.model.game.ProBuilds.ProGame;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ProBuildsServiceTest {

    private static final String BASE = "https://api.opendota.test/api";
    private static final String IDS = """
            {"1":"pudge_meat_hook","2":"pudge_rot","3":"pudge_flesh_heap","4":"pudge_dismember",
             "9":"special_bonus_armor_5"}""";
    private static final String PRO_MATCHES = """
            [{"match_id":101,"start_time":1700000000,"radiant_win":true,"radiant":true,"league_name":"Liga A"},
             {"match_id":102,"start_time":1699990000,"radiant_win":true,"radiant":false,"league_name":"Liga B"},
             {"match_id":103,"start_time":1699980000,"radiant_win":false,"radiant":true,"league_name":"Liga C"}]""";
    private static final String MATCH_101 = """
            {"match_id":101,"start_time":1700000000,"duration":2400,"radiant_win":true,"players":[
              {"hero_id":1,"isRadiant":true},
              {"hero_id":14,"isRadiant":true,"name":"Pro Um","personaname":"um","kills":5,"deaths":2,"assists":9,
               "ability_upgrades_arr":[1,2,1,3,1,4,1,2,9],
               "purchase_log":[{"time":-80,"key":"tango"},{"time":-70,"key":"boots"},
                 {"time":600,"key":"recipe_blink"},{"time":650,"key":"blink"},{"time":700,"key":"blink"}]}]}""";
    private static final String MATCH_102 = """
            {"match_id":102,"start_time":1699990000,"duration":1800,"radiant_win":true,"players":[
              {"hero_id":14,"isRadiant":false,"name":"","personaname":"apelido",
               "ability_upgrades_arr":[2,1,1,3],"purchase_log":[{"time":900,"key":"blade_mail"}]}]}""";

    private MockRestServiceServer server;
    private ProBuildsService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        server = MockRestServiceServer.bindTo(builder).build();
        OpenDotaProperties props =
                new OpenDotaProperties(BASE, "", 6000, 1, Duration.ofMillis(1), null, null, null);
        OpenDotaClient client = new OpenDotaClient(
                builder.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new ProBuildsService(client, Caffeine.newBuilder().<Integer, ProBuilds>build(),
                Caffeine.newBuilder().<String, Map<String, String>>build());
    }

    @Test
    void juntaAsPartidasDosProfissionais() {
        server.expect(once(), requestTo(BASE + "/constants/ability_ids"))
                .andRespond(withSuccess(IDS, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/heroes/14/matches"))
                .andRespond(withSuccess(PRO_MATCHES, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/matches/101"))
                .andRespond(withSuccess(MATCH_101, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(BASE + "/matches/102"))
                .andRespond(withSuccess(MATCH_102, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/matches/103")).andRespond(withServerError());

        ProBuilds builds = service.builds(14);

        assertThat(builds.games()).hasSize(2);
        ProGame um = builds.games().getFirst();
        assertThat(um.player()).isEqualTo("Pro Um");
        assertThat(um.won()).isTrue();
        assertThat(um.durationMinutes()).isEqualTo(40);
        assertThat(um.items()).containsExactly(new ItemTiming("boots", 0), new ItemTiming("blink", 10));
        assertThat(um.skills()).startsWith("pudge_meat_hook", "pudge_rot").endsWith("special_bonus_armor_5");
        ProGame dois = builds.games().get(1);
        assertThat(dois.player()).isEqualTo("apelido");
        assertThat(dois.won()).isFalse();

        assertThat(builds.skillOrder()).hasSize(9);
        LevelPick primeiro = builds.skillOrder().getFirst();
        assertThat(primeiro.share()).isEqualTo(0.5);
        LevelPick terceiro = builds.skillOrder().get(2);
        assertThat(terceiro.ability()).isEqualTo("pudge_meat_hook");
        assertThat(terceiro.share()).isEqualTo(1.0);
        assertThat(terceiro.winRate()).isEqualTo(0.5);
        assertThat(builds.skillOrder().get(8).talent()).isTrue();
    }
}
