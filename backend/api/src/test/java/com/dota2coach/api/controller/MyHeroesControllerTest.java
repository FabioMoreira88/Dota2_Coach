package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.MyHeroesService;
import com.dota2coach.collector.service.HeroComparisonService;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.game.HeroComparison;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(MyHeroesController.class)
@Import(SecurityConfig.class)
class MyHeroesControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MyHeroesService heroes;

    @MockitoBean
    private HeroComparisonService comparison;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void comparacaoDoJogadorNoHeroi() throws Exception {
        when(comparison.compare(34839344L, 14)).thenReturn(new HeroComparison(14, 20, List.of(
                new HeroComparison.Metric("gold_per_min", "Ouro/min", true, 520, 0.5,
                        List.of(new HeroComparison.Point(0.5, 520))))));

        mvc.perform(get("/api/v1/me/herois/14/comparacao").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.games").value(20))
                .andExpect(jsonPath("$.metrics[0].percentile").value(0.5));
    }

    @Test
    void semLoginNaoAbre() throws Exception {
        mvc.perform(get("/api/v1/me/herois/14/comparacao")).andExpect(status().isUnauthorized());
    }
}
