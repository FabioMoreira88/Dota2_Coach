package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.HeroMoversService;
import com.dota2coach.core.model.HeroMovers;
import com.dota2coach.core.model.SteamId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HeroMoversController.class)
@Import(SecurityConfig.class)
class HeroMoversControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private HeroMoversService movers;

    @Test
    void mostraQuemSubiuEQuemCaiu() throws Exception {
        when(movers.movers()).thenReturn(new HeroMovers("7.42", "7.41",
                List.of(new HeroMovers.Mover(14, 0.53, 0.50, 5000)), List.of()));

        mvc.perform(get("/api/v1/constantes/meta/tendencias")
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousPatch").value("7.41"))
                .andExpect(jsonPath("$.sincePatch[0].heroId").value(14));
    }
}
