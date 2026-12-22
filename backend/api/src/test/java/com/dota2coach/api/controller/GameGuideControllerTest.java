package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.collector.service.GameGuideService;
import com.dota2coach.collector.service.HeroHistoryService;
import com.dota2coach.collector.service.HeroMatchupService;
import com.dota2coach.collector.service.ProBuildsService;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroHistory;
import com.dota2coach.core.model.game.HeroMatchupsView;
import com.dota2coach.core.model.game.ItemCard;
import com.dota2coach.core.model.game.ProBuilds;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(GameGuideController.class)
@Import(SecurityConfig.class)
class GameGuideControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GameGuideService guide;

    @MockitoBean
    private HeroMatchupService matchups;

    @MockitoBean
    private HeroHistoryService history;

    @MockitoBean
    private ProBuildsService proBuilds;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void listaOsHeroisEItens() throws Exception {
        when(guide.heroes()).thenReturn(List.of(
                new HeroCard(1, "antimage", "Anti-Mage", "agi", "Melee", List.of("Carry"), 1)));
        when(guide.items()).thenReturn(List.of(
                new ItemCard(1, "blink", "Adaga de Translocação", "Blink Dagger", 2250, "component", List.of(), null)));

        mvc.perform(get("/api/v1/jogo/herois").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].key").value("antimage"))
                .andExpect(jsonPath("$[0].complexity").value(1));
        mvc.perform(get("/api/v1/jogo/itens").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Adaga de Translocação"));
    }

    @Test
    void heroiOuItemQueNaoExisteDa404() throws Exception {
        when(guide.hero(999)).thenReturn(Optional.empty());
        when(guide.item(999)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/jogo/herois/999").with(player())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/jogo/itens/999").with(player())).andExpect(status().isNotFound());
    }

    @Test
    void confrontosDoHeroi() throws Exception {
        when(matchups.matchups(14)).thenReturn(new HeroMatchupsView(14, 0.51,
                List.of(new HeroMatchupsView.Pair(1, 1000, 0.6)), List.of(), List.of(), List.of(), List.of()));

        mvc.perform(get("/api/v1/jogo/herois/14/confrontos").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strongAgainst[0].id").value(1))
                .andExpect(jsonPath("$.heroWinRate").value(0.51));
    }

    @Test
    void historiaDoHeroi() throws Exception {
        when(history.history(59)).thenReturn(Optional.of(new HeroHistory(59, "huskar", List.of(
                new HeroHistory.PatchChange("7.42", "2026-11-18T21:28:07Z", 3, 1, 0, 0, 0,
                        List.of(new HeroHistory.AbilityChange("huskar_life_break", 2)))))));
        when(history.history(999)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/jogo/herois/59/historia").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patches[0].patch").value("7.42"))
                .andExpect(jsonPath("$.patches[0].abilities[0].key").value("huskar_life_break"));
        mvc.perform(get("/api/v1/jogo/herois/999/historia").with(player())).andExpect(status().isNotFound());
    }

    @Test
    void buildsDosProfissionais() throws Exception {
        when(proBuilds.builds(14)).thenReturn(new ProBuilds(14,
                List.of(new ProBuilds.LevelPick(1, "pudge_meat_hook", false, 0.8, 0.6)), List.of()));

        mvc.perform(get("/api/v1/jogo/herois/14/profissionais").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skillOrder[0].ability").value("pudge_meat_hook"));
    }

    @Test
    void semLoginNaoAbre() throws Exception {
        mvc.perform(get("/api/v1/jogo/herois")).andExpect(status().isUnauthorized());
    }
}
