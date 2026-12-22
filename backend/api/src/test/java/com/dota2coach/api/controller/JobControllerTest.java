package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.dto.response.RecentMatchResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.JobRejectedException;
import com.dota2coach.api.service.JobRejectedException.Reason;
import com.dota2coach.api.service.JobService;
import com.dota2coach.api.service.MyMatchesService;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.HeroItemsService;
import com.dota2coach.collector.service.HeroPositionItemsService;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.GameConstant;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroPositionShare;
import com.dota2coach.core.model.Job;
import com.dota2coach.core.model.SteamId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({JobController.class, MyMatchesController.class, GameConstantsController.class})
@Import(SecurityConfig.class)
class JobControllerTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-12T20:00:00Z");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JobService jobs;

    @MockitoBean
    private MyMatchesService myMatches;

    @MockitoBean
    private GameConstantsService constants;

    @MockitoBean
    private HeroItemsService heroItems;

    @MockitoBean
    private MetaService meta;

    @MockitoBean
    private HeroPositionItemsService positionItems;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(ACCOUNT).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    private static Job job(long id, JobType type, Long matchId, boolean ai) {
        Job job = new Job(ACCOUNT, type, matchId, Position.MID, ai, NOW);
        ReflectionTestUtils.setField(job, "id", id);
        return job;
    }

    @Test
    void semLoginOuSemCsrfNadaComeca() throws Exception {
        mvc.perform(post("/api/v1/me/raio-x").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/me/raio-x").with(player()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/jobs/1")).andExpect(status().isUnauthorized());
        verify(jobs, never()).startXRay(anyLong(), anyBoolean());
    }

    @Test
    void comecaORaioXEDevolveOJobNaFila() throws Exception {
        when(jobs.startXRay(ACCOUNT, true)).thenReturn(job(5, JobType.RAIO_X, null, true));

        mvc.perform(post("/api/v1/me/raio-x").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"diagnose\":true}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.type").value("RAIO_X"))
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andExpect(jsonPath("$.usesAi").value(true));
    }

    @Test
    void comecaAAnaliseComAPosicaoDaPartida() throws Exception {
        when(jobs.startMatch(ACCOUNT, 9129262678L, Position.SOFT_SUPPORT, false))
                .thenReturn(job(6, JobType.PARTIDA, 9129262678L, false));

        mvc.perform(post("/api/v1/me/partidas/9129262678/analise").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":\"SOFT_SUPPORT\",\"comment\":false}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.matchId").value(9129262678L));
    }

    @Test
    void recusasViramStatusComAMensagem() throws Exception {
        when(jobs.startXRay(ACCOUNT, true)).thenThrow(new JobRejectedException(Reason.AI_LIMIT_REACHED, "limite"));
        when(jobs.startXRay(ACCOUNT, false)).thenThrow(new JobRejectedException(Reason.ALREADY_RUNNING, "andamento"));
        when(jobs.startMatch(anyLong(), anyLong(), any(), anyBoolean()))
                .thenThrow(new JobRejectedException(Reason.AI_UNAVAILABLE, "indisponível"));

        mvc.perform(post("/api/v1/me/raio-x").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"diagnose\":true}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("AI_LIMIT_REACHED"))
                .andExpect(jsonPath("$.message").value("limite"));
        mvc.perform(post("/api/v1/me/raio-x").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"diagnose\":false}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/me/partidas/1/analise").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"comment\":true}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void posicaoInvalidaOuPartidaInvalidaSao400() throws Exception {
        mvc.perform(post("/api/v1/me/partidas/1/analise").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"position\":\"JUNGLE\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/me/partidas/0/analise").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void andamentoSoDaPropriaConta() throws Exception {
        Job done = job(5, JobType.RAIO_X, null, false);
        done.start(NOW);
        done.result(42L);
        done.done("Raio-X pronto.", NOW.plusSeconds(60));
        when(jobs.find(ACCOUNT, 5)).thenReturn(Optional.of(done));
        when(jobs.find(ACCOUNT, 6)).thenReturn(Optional.empty());

        mvc.perform(get("/api/v1/jobs/5").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.resultId").value(42))
                .andExpect(jsonPath("$.message").value("Raio-X pronto."));
        mvc.perform(get("/api/v1/jobs/6").with(player())).andExpect(status().isNotFound());
    }

    @Test
    void usoDaIaHoje() throws Exception {
        when(jobs.aiUsage(ACCOUNT)).thenReturn(new JobService.AiUsage(Plano.GRATIS, 5, 7, 1, 1, 0, 0, 5, 2, null));

        mvc.perform(get("/api/v1/me/uso-ia").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("GRATIS"))
                .andExpect(jsonPath("$.planName").value("Grátis"))
                .andExpect(jsonPath("$.dailyLimit").value(5))
                .andExpect(jsonPath("$.usedToday").value(7))
                .andExpect(jsonPath("$.diagnosisMonthlyLimit").value(1))
                .andExpect(jsonPath("$.diagnosesThisMonth").value(1))
                .andExpect(jsonPath("$.diagnosisRemaining").value(0))
                .andExpect(jsonPath("$.commentMonthlyLimit").value(0))
                .andExpect(jsonPath("$.commentRemaining").value(0))
                .andExpect(jsonPath("$.xrayMonthlyLimit").value(5))
                .andExpect(jsonPath("$.xraysThisMonth").value(2));
    }

    @Test
    void partidasRecentesDaContaLogada() throws Exception {
        when(myMatches.recentMatches(ACCOUNT, 0)).thenReturn(List.of(new RecentMatchResponse(9129262678L, NOW, 2460,
                84, "Ogre Magi", true, 7, 3, 12, true, true, true, false, List.of(1, 116), 0, Position.MID, "meio", true)));

        mvc.perform(get("/api/v1/me/partidas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/me/partidas").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].heroName").value("Ogre Magi"))
                .andExpect(jsonPath("$[0].analyzed").value(true));
    }

    @Test
    void partidasPorPagina() throws Exception {
        when(myMatches.recentMatches(ACCOUNT, 3)).thenReturn(List.of());

        mvc.perform(get("/api/v1/me/partidas").param("pagina", "3").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        verify(myMatches).recentMatches(ACCOUNT, 3);
        mvc.perform(get("/api/v1/me/partidas").param("pagina", "-1").with(player()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/me/partidas").param("pagina", "25").with(player()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void constantesComAChaveDasImagens() throws Exception {
        when(constants.heroes()).thenReturn(List.of(new GameConstant(35, "sniper", "Sniper")));
        when(constants.items()).thenReturn(List.of(new GameConstant(1, "blink", "Blink Dagger")));

        mvc.perform(get("/api/v1/constantes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/constantes").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heroes[0].key").value("sniper"))
                .andExpect(jsonPath("$.items[0].key").value("blink"))
                .andExpect(jsonPath("$.items[0].name").value("Blink Dagger"));
    }

    @Test
    void itensMaisCompradosNoHeroi() throws Exception {
        when(heroItems.popular(35)).thenReturn(new HeroItemBuild(35, List.of(new HeroItemBuild.Phase("MID",
                List.of(new HeroItemBuild.ItemCount(116, 300))))));

        mvc.perform(get("/api/v1/constantes/herois/35/itens").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phases[0].phase").value("MID"))
                .andExpect(jsonPath("$.phases[0].items[0].itemId").value(116));
        mvc.perform(get("/api/v1/constantes/herois/0/itens").with(player())).andExpect(status().isBadRequest());
    }

    @Test
    void metaDoPatchAtual() throws Exception {
        when(meta.current()).thenReturn(new CurrentMeta("7.40", Instant.parse("2026-11-20T00:00:00Z"), List.of(
                new CurrentMeta.HeroStats(35, List.of(1, 2, 3, 4, 5, 6, 7, 8), List.of(1, 1, 1, 2, 2, 3, 3, 4), 12, 5, 30))));

        mvc.perform(get("/api/v1/constantes/meta").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patch").value("7.40"))
                .andExpect(jsonPath("$.heroes[0].heroId").value(35))
                .andExpect(jsonPath("$.heroes[0].picks[7]").value(8))
                .andExpect(jsonPath("$.heroes[0].proBan").value(30));
    }

    @Test
    void itensPorPosicaoQuandoAStratzEstaConfigurada() throws Exception {
        when(positionItems.enabled()).thenReturn(true);
        when(positionItems.positions(35)).thenReturn(List.of(new HeroPositionShare(2, 900)));
        when(positionItems.popular(35, 2)).thenReturn(new HeroItemBuild(35, List.of(new HeroItemBuild.Phase("LATE",
                List.of(new HeroItemBuild.ItemCount(116, 50))))));

        mvc.perform(get("/api/v1/constantes/herois/35/posicoes").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].position").value(2))
                .andExpect(jsonPath("$[0].matches").value(900));
        mvc.perform(get("/api/v1/constantes/herois/35/itens").param("posicao", "2").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phases[0].phase").value("LATE"));
        mvc.perform(get("/api/v1/constantes/herois/35/itens").param("posicao", "6").with(player()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void semStratzAPosicaoCaiNaBuildGeral() throws Exception {
        when(positionItems.enabled()).thenReturn(false);
        when(heroItems.popular(35)).thenReturn(new HeroItemBuild(35, List.of()));

        mvc.perform(get("/api/v1/constantes/herois/35/itens").param("posicao", "1").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.heroId").value(35));
    }
}
