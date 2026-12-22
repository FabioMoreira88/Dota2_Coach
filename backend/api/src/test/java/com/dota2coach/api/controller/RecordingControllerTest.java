package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.GsiRecordingsService;
import com.dota2coach.api.service.PlanoInsuficienteException;
import com.dota2coach.api.service.PlanoService;
import com.dota2coach.api.service.RecorderException;
import com.dota2coach.api.service.RecorderService;
import com.dota2coach.api.service.RecordingNotConfiguredException;
import com.dota2coach.core.model.RecorderDevice;
import com.dota2coach.core.model.SteamId;
import java.time.Instant;
import java.util.List;
import org.hamcrest.Matchers;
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

@WebMvcTest(RecordingController.class)
@Import(SecurityConfig.class)
class RecordingControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GsiRecordingsService recordings;

    @MockitoBean
    private RecorderService recorder;

    @MockitoBean
    private PlanoService planos;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void situacaoDoGravadorSoComLogin() throws Exception {
        when(recordings.status(34839344L)).thenReturn(new RecordingStatusResponse(true, true, false, 3, 8100000002L,
                Instant.parse("2026-12-14T21:50:00Z"), true, true, false, true));

        mvc.perform(get("/api/v1/gravacao")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/gravacao").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recorderOnline").value(true))
                .andExpect(jsonPath("$.recordedMatches").value(3))
                .andExpect(jsonPath("$.lastMatchId").value(8100000002L));
    }

    @Test
    void arquivoDeConfiguracaoVemComoDownload() throws Exception {
        when(recordings.configFile()).thenReturn("\"Raio-X Coach\"\n{\n}\n");

        mvc.perform(get("/api/v1/gravacao/configuracao")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/gravacao/configuracao").with(player()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        Matchers.containsString("attachment; filename=\"gamestate_integration_dota2coach.cfg\"")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(Matchers.startsWith("\"Raio-X Coach\"")));
    }

    @Test
    void pareiaComOCodigoDoApp() throws Exception {
        mvc.perform(post("/api/v1/gravacao/parear").with(player()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"abc-234\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/gravacao/parear").with(player()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"abc-234\"}"))
                .andExpect(status().isNoContent());
        verify(recorder).confirm(34839344L, "abc-234");
    }

    @Test
    void semAGravacaoNoPlanoNaoPareia() throws Exception {
        doThrow(new PlanoInsuficienteException("A gravação da partida faz parte do Pro."))
                .when(planos).exigirGravacao(34839344L);

        mvc.perform(post("/api/v1/gravacao/parear").with(player()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"abc-234\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAN_REQUIRED"))
                .andExpect(jsonPath("$.message").value("A gravação da partida faz parte do Pro."));
        verify(recorder, never()).confirm(anyLong(), anyString());
    }

    @Test
    void codigoErradoDa404() throws Exception {
        doThrow(new RecorderException(RecorderException.Reason.CODE_NOT_FOUND, "Código não encontrado."))
                .when(recorder).confirm(34839344L, "XXXXXX");

        mvc.perform(post("/api/v1/gravacao/parear").with(player()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"XXXXXX\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CODE_NOT_FOUND"));
    }

    @Test
    void listaEDesconectaAparelhos() throws Exception {
        RecorderDevice device = new RecorderDevice(34839344L, "PC da sala", "hash",
                Instant.parse("2026-12-14T21:00:00Z"));
        ReflectionTestUtils.setField(device, "id", 7L);
        when(recorder.devices(34839344L)).thenReturn(List.of(device));

        mvc.perform(get("/api/v1/gravacao/aparelhos").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].name").value("PC da sala"));
        mvc.perform(delete("/api/v1/gravacao/aparelhos/7").with(player()).with(csrf()))
                .andExpect(status().isNoContent());
        verify(recorder).revoke(34839344L, 7L);
    }

    @Test
    void semTokenAvisaQueFaltaConfigurar() throws Exception {
        when(recordings.configFile()).thenThrow(new RecordingNotConfiguredException());

        mvc.perform(get("/api/v1/gravacao/configuracao").with(player()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GSI_TOKEN_MISSING"));
    }
}
