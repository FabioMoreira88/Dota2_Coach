package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.dto.response.EvolutionResponse;
import com.dota2coach.api.dto.response.PainelResponse;
import com.dota2coach.api.dto.response.XRaySummaryResponse;
import com.dota2coach.api.mapper.PlayerSummaryMapper;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.EvolutionService;
import com.dota2coach.api.service.RankHistoryService;
import com.dota2coach.api.service.MeReadService;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.service.PlayerProfileService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({MyHistoryController.class, MeController.class})
@Import({SecurityConfig.class, PlayerSummaryMapper.class})
class MyHistoryControllerTest {

    private static final long ACCOUNT = 34839344L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MeReadService read;

    @MockitoBean
    private EvolutionService evolution;

    @MockitoBean
    private RankHistoryService rankHistory;

    @MockitoBean
    private PlayerProfileService profiles;

    @MockitoBean
    private PlayerDataService playerDataService;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(ACCOUNT).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void semLoginNadaDaContaAparece() throws Exception {
        mvc.perform(get("/api/v1/me/painel")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me/raio-x/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me/partidas/analises")).andExpect(status().isUnauthorized());
    }

    @Test
    void painelDaContaLogada() throws Exception {
        when(read.painel(ACCOUNT)).thenReturn(new PainelResponse(Position.MID,
                new XRaySummaryResponse(7, Instant.parse("2026-12-01T12:00:00Z"), Position.MID, 20, true),
                Instant.parse("2026-12-01T12:01:00Z"), List.of(), List.of(), List.of()));

        mvc.perform(get("/api/v1/me/painel").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value("MID"))
                .andExpect(jsonPath("$.latestXRay.id").value(7))
                .andExpect(jsonPath("$.latestXRay.diagnosed").value(true));
    }

    @Test
    void raioXOuPartidaDeOutraContaOuInexistenteDa404() throws Exception {
        when(read.xRay(ACCOUNT, 99L)).thenReturn(Optional.empty());
        when(read.matchReview(ACCOUNT, 123L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/me/raio-x/99").with(player()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/v1/me/partidas/123/analise").with(player()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Esta partida ainda não foi analisada."));
        mvc.perform(get("/api/v1/me/raio-x/abc").with(player())).andExpect(status().isBadRequest());
    }

    @Test
    void posicaoEscolhidaPeloJogador() throws Exception {
        mvc.perform(put("/api/v1/me/posicao").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"position\":\"MID\"}"))
                .andExpect(status().isNoContent());
        Mockito.verify(profiles).changePosition(ACCOUNT, Position.MID);

        mvc.perform(put("/api/v1/me/posicao").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"position\":\"jungle\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/me/posicao").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/me/posicao").with(player())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"position\":\"MID\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void meTrazAPosicaoInformada() throws Exception {
        when(profiles.position(ACCOUNT)).thenReturn(Optional.of(Position.OFFLANE));
        when(playerDataService.getSummary(ACCOUNT))
                .thenThrow(new com.dota2coach.core.exception.PlayerNotFoundException(ACCOUNT));

        mvc.perform(get("/api/v1/me").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(ACCOUNT))
                .andExpect(jsonPath("$.position").value("OFFLANE"));
    }

    @Test
    void evolucaoDaContaLogada() throws Exception {
        when(evolution.evolution(ACCOUNT)).thenReturn(new EvolutionResponse(List.of(new EvolutionResponse.XRayPoint(7,
                Instant.parse("2026-12-01T12:00:00Z"), 0.5, 512.0, 40.0, 1.2, 1.0, 0.8, 0.5, 180.0, 3.1)), List.of(),
                List.of()));

        mvc.perform(get("/api/v1/me/evolucao")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me/evolucao").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xRays[0].goldPerMin").value(512.0));
    }
}
