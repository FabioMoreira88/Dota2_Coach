package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.game.HeroHistory;
import com.dota2coach.core.model.game.HeroHistory.AbilityChange;
import com.dota2coach.core.model.game.HeroHistory.PatchChange;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class HeroHistoryServiceTest {

    private static final String OPENDOTA = "https://api.opendota.test/api";
    private static final String HEROES = """
            {"59":{"id":59,"name":"npc_dota_hero_huskar","localized_name":"Huskar"}}""";
    private static final String PATCHES = """
            [{"name":"7.41","date":"2026-08-01T00:00:00Z","id":60},{"name":"7.42","date":"2026-11-18T21:28:07Z","id":61}]""";
    private static final String NOTES = """
            {"7_41":{"heroes":{"huskar":["Base armor increased by 1"]}},
             "7_41a":{"heroes":{"axe":["Base damage increased by 2"]}},
             "7_42":{"heroes":{"huskar":{
                "huskar_life_break":["Cooldown decreased","Magic Resistance increased"],
                "huskar_burning_spear":["Burn increased"],
                "huskar_burning_spear_info":["Now pierces debuff immunity"],
                "talents":["Level 10 talent changed"],
                "hero_innate_huskar_blood_magic":["Health cost reduced"],
                "huskar_innate_blood_magic":["Moved to innate"],
                "hero_facet_Title":"Facets",
                "general":["Strength gain increased"]}}},
             "7_42a":{"heroes":{"huskar":{"talents":[]}}}}""";

    private MockRestServiceServer server;
    private HeroHistoryService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder od = RestClient.builder().baseUrl(OPENDOTA);
        server = MockRestServiceServer.bindTo(od).build();
        OpenDotaProperties props = new OpenDotaProperties(OPENDOTA, "", 6000, 1, null, null, null, null);
        OpenDotaClient client =
                new OpenDotaClient(od.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        service = new HeroHistoryService(client,
                Caffeine.newBuilder().<Integer, Optional<HeroHistory>>build(),
                Caffeine.newBuilder().<String, Map<String, JsonNode>>build());
    }

    @Test
    void contaAsMudancasDoHeroiPorPatch() {
        server.expect(once(), requestTo(OPENDOTA + "/constants/heroes"))
                .andRespond(withSuccess(HEROES, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(OPENDOTA + "/constants/patch"))
                .andRespond(withSuccess(PATCHES, MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(OPENDOTA + "/constants/patchnotes"))
                .andRespond(withSuccess(NOTES, MediaType.APPLICATION_JSON));

        HeroHistory history = service.history(59).orElseThrow();
        service.history(59);

        assertThat(history.heroKey()).isEqualTo("huskar");
        assertThat(history.patches()).extracting(PatchChange::patch).containsExactly("7.41", "7.42");
        PatchChange first = history.patches().getFirst();
        assertThat(first.general()).isEqualTo(1);
        assertThat(first.date()).isEqualTo("2026-08-01T00:00:00Z");
        PatchChange last = history.patches().get(1);
        assertThat(last.total()).isEqualTo(8);
        assertThat(last.talents()).isEqualTo(1);
        assertThat(last.innate()).isEqualTo(2);
        assertThat(last.facets()).isZero();
        assertThat(last.abilities()).containsExactly(new AbilityChange("huskar_life_break", 2),
                new AbilityChange("huskar_burning_spear", 2));
        server.verify();
    }

    @Test
    void heroiDesconhecidoNaoTemHistoria() {
        server.expect(once(), requestTo(OPENDOTA + "/constants/heroes"))
                .andRespond(withSuccess(HEROES, MediaType.APPLICATION_JSON));

        assertThat(service.history(999)).isEmpty();
    }
}
