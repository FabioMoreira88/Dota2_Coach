package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.client.valve.ValveDatafeedClient;
import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.model.game.HeroAbility;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.dota2coach.core.model.game.ItemCard;
import com.dota2coach.core.model.game.ItemDetail;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GameGuideServiceTest {

    private static final String OPENDOTA = "https://api.opendota.test/api";
    private static final String VALVE = "https://valve.test/datafeed";

    private MockRestServiceServer openDotaServer;
    private MockRestServiceServer valveServer;
    private GameGuideService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder od = RestClient.builder().baseUrl(OPENDOTA);
        openDotaServer = MockRestServiceServer.bindTo(od).build();
        OpenDotaProperties props = new OpenDotaProperties(OPENDOTA, "", 6000, 1, null, null, null, null);
        OpenDotaClient openDota = new OpenDotaClient(
                od.build(), props, new RequestRateLimiter(6000, () -> 0L, d -> { }), d -> { });
        RestClient.Builder vb = RestClient.builder().baseUrl(VALVE);
        valveServer = MockRestServiceServer.bindTo(vb).build();
        service = new GameGuideService(openDota, new ValveDatafeedClient(vb.build(), "brazilian"),
                Caffeine.newBuilder().<String, List<?>>build(),
                Caffeine.newBuilder().<Integer, Optional<HeroDetail>>build(),
                Caffeine.newBuilder().<Integer, Optional<ItemDetail>>build());
    }

    private void heroLists() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/constants/heroes"))
                .andRespond(withSuccess(new ClassPathResource("opendota/constants-heroes.json"),
                        MediaType.APPLICATION_JSON));
        valveServer.expect(once(), requestTo(VALVE + "/herolist?language=brazilian"))
                .andRespond(withSuccess(new ClassPathResource("valve/herolist.json"), MediaType.APPLICATION_JSON));
    }

    private void itemLists() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/constants/items"))
                .andRespond(withSuccess(new ClassPathResource("valve/guide-items.json"), MediaType.APPLICATION_JSON));
        valveServer.expect(once(), requestTo(VALVE + "/itemlist?language=brazilian"))
                .andRespond(withSuccess(new ClassPathResource("valve/itemlist.json"), MediaType.APPLICATION_JSON));
    }

    @Test
    void heroisEmOrdemAlfabeticaComComplexidadeDaValve() {
        heroLists();

        List<HeroCard> heroes = service.heroes();
        service.heroes();

        assertThat(heroes).extracting(HeroCard::name).isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER);
        HeroCard am = heroes.stream().filter(h -> h.id() == 1).findFirst().orElseThrow();
        assertThat(am.key()).isEqualTo("antimage");
        assertThat(am.complexity()).isEqualTo(1);
        assertThat(heroes.stream().filter(h -> h.id() == 35).findFirst().orElseThrow().complexity()).isNull();
        openDotaServer.verify();
        valveServer.verify();
    }

    @Test
    void semAValveAGradeSaiSoComAOpenDota() {
        openDotaServer.expect(once(), requestTo(OPENDOTA + "/constants/heroes"))
                .andRespond(withSuccess(new ClassPathResource("opendota/constants-heroes.json"),
                        MediaType.APPLICATION_JSON));
        valveServer.expect(once(), requestTo(VALVE + "/herolist?language=brazilian")).andRespond(withServerError());

        assertThat(service.heroes()).hasSize(4).allSatisfy(h -> assertThat(h.complexity()).isNull());
    }

    @Test
    void heroiComSkillsTextosPreenchidosETalentos() {
        heroLists();
        valveServer.expect(once(), requestTo(VALVE + "/herodata?language=brazilian&hero_id=1"))
                .andRespond(withSuccess(new ClassPathResource("valve/herodata-1.json"), MediaType.APPLICATION_JSON));

        HeroDetail am = service.hero(1).orElseThrow();
        service.hero(1);

        assertThat(am.hero().name()).isEqualTo("Anti-Mage");
        assertThat(am.hype()).isEqualTo("Anti-Mage drena mana a cada ataque.");
        assertThat(am.stats().agiGain()).isEqualTo(2.8);
        assertThat(am.abilities()).extracting(HeroAbility::key)
                .containsExactly("antimage_mana_break", "antimage_blink", "antimage_mana_void");

        HeroAbility breakAbility = am.abilities().get(0);
        assertThat(breakAbility.description())
                .isEqualTo("Queima 25 / 30 / 35 / 40 de mana a cada ataque e causa 65% do mana queimado como dano.");
        assertThat(breakAbility.notes()).containsExactly("Ilusões queimam 50% do valor.");
        assertThat(breakAbility.passive()).isTrue();
        assertThat(breakAbility.damageType()).isEqualTo("physical");
        assertThat(breakAbility.piercesImmunity()).isTrue();
        assertThat(breakAbility.values()).extracting(v -> v.label())
                .containsExactly("Mana queimado por ataque", "Mana queimado como dano");

        HeroAbility blink = am.abilities().get(1);
        assertThat(blink.cooldowns()).containsExactly(10.5, 9.0, 7.5, 6.0);
        assertThat(blink.hasScepter()).isTrue();
        assertThat(blink.damageType()).isNull();

        HeroAbility voidAbility = am.abilities().get(2);
        assertThat(voidAbility.ultimate()).isTrue();
        assertThat(voidAbility.description()).isEqualTo("Causa 0.8 / 0.95 / 1.1 de dano por ponto de mana que falta.");
        assertThat(voidAbility.piercesImmunity()).isFalse();
        assertThat(voidAbility.selfDamage()).isFalse();

        assertThat(am.talents()).extracting(t -> t.level() + " " + t.name()).containsExactly(
                "10 +10% de mana queimado como dano",
                "10 +20 de velocidade de movimento",
                "15 -1s de recarga da Translocação");
        openDotaServer.verify();
        valveServer.verify();
    }

    @Test
    void skillQueMachucaOProprioHeroi() {
        heroLists();
        valveServer.expect(once(), requestTo(VALVE + "/herodata?language=brazilian&hero_id=14"))
                .andRespond(withSuccess(new ClassPathResource("valve/herodata-14.json"),
                        MediaType.APPLICATION_JSON));

        HeroAbility rot = service.hero(14).orElseThrow().abilities().get(0);

        assertThat(rot.selfDamage()).isTrue();
        assertThat(rot.damageType()).isEqualTo("magical");
    }

    @Test
    void heroiQueNaoExisteFicaVazio() {
        heroLists();

        assertThat(service.hero(999)).isEmpty();
    }

    @Test
    void itensSoOsQueExistemHojeSemReceitaEmOrdemDeCusto() {
        itemLists();

        List<ItemCard> items = service.items();

        assertThat(items).extracting(ItemCard::key)
                .containsExactly("ogre_axe", "mithril_hammer", "blink", "black_king_bar");
        ItemCard bkb = items.get(3);
        assertThat(bkb.name()).isEqualTo("Bastão Preto da Realeza");
        assertThat(bkb.englishName()).isEqualTo("Black King Bar");
        assertThat(bkb.components()).containsExactly("mithril_hammer", "ogre_axe");
        assertThat(bkb.neutralTier()).isNull();
    }

    @Test
    void itemComBonusTrechosEReceita() {
        itemLists();
        valveServer.expect(once(), requestTo(VALVE + "/itemdata?language=brazilian&item_id=116"))
                .andRespond(withSuccess(new ClassPathResource("valve/itemdata-116.json"),
                        MediaType.APPLICATION_JSON));
        valveServer.expect(once(), requestTo(VALVE + "/itemdata?language=brazilian&item_id=22"))
                .andRespond(withSuccess("{\"result\":{\"data\":{\"items\":[]}}}", MediaType.APPLICATION_JSON));

        ItemDetail bkb = service.item(116).orElseThrow();

        assertThat(bkb.bonuses()).extracting(b -> b.label() + " " + b.value())
                .containsExactly("Força +10", "Dano +24");
        assertThat(bkb.sections()).hasSize(1);
        assertThat(bkb.sections().get(0).title()).isEqualTo("Ativa: Avatar");
        assertThat(bkb.sections().get(0).text()).isEqualTo(
                "Concede 60% de resistência a magia e imunidade a magia.\n\nDuração: 9 / 8 / 7s\n"
                        + "Tipo de dissipação: Básica");
        assertThat(bkb.notes()).containsExactly("Comprar outro não reinicia a duração.");
        assertThat(bkb.cooldown()).isEqualTo(95.0);
        assertThat(bkb.manaCost()).isEqualTo(50.0);

        ItemDetail axe = service.item(22).orElseThrow();
        assertThat(axe.buildsInto()).containsExactly("black_king_bar");
        assertThat(axe.sections()).isEmpty();
    }
}
