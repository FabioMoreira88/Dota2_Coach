package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.collector.service.AbilityInteractionService;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.model.game.AbilityInteraction;
import com.dota2coach.core.model.game.AbilityInteractions;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AbilityInteractionController.class)
@Import(SecurityConfig.class)
class AbilityInteractionControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AbilityInteractionService interactions;

    @Test
    void listaAsSkills() throws Exception {
        when(interactions.all()).thenReturn(new AbilityInteractions(true, 1, 1, List.of(new AbilityInteraction(14,
                "pudge", "Pudge", "pudge_dismember", "Desmembrar", true, "magical", true, "strong"))));

        mvc.perform(get("/api/v1/jogo/skills").with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                        new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                        List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0].piercesImmunity").value(true))
                .andExpect(jsonPath("$.skills[0].dispellable").value("strong"));
    }

    @Test
    void semLoginNaoAbre() throws Exception {
        mvc.perform(get("/api/v1/jogo/skills")).andExpect(status().isUnauthorized());
    }
}
