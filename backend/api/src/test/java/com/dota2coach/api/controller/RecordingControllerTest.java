package com.dota2coach.api.controller;

import static org.mockito.Mockito.when;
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
import com.dota2coach.api.service.RecordingNotConfiguredException;
import com.dota2coach.core.model.SteamId;
import java.time.Instant;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(RecordingController.class)
@Import(SecurityConfig.class)
class RecordingControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GsiRecordingsService recordings;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(34839344L).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void situacaoDoGravadorSoComLogin() throws Exception {
        when(recordings.status()).thenReturn(new RecordingStatusResponse(true, true, false, 3, 8100000002L,
                Instant.parse("2026-12-14T21:50:00Z")));

        mvc.perform(get("/api/v1/gravacao")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/gravacao").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recorderOnline").value(true))
                .andExpect(jsonPath("$.recordedMatches").value(3))
                .andExpect(jsonPath("$.lastMatchId").value(8100000002L));
    }

    @Test
    void arquivoDeConfiguracaoVemComoDownload() throws Exception {
        when(recordings.configFile()).thenReturn("\"Dota 2 Coach\"\n{\n}\n");

        mvc.perform(get("/api/v1/gravacao/configuracao")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/gravacao/configuracao").with(player()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        Matchers.containsString("attachment; filename=\"gamestate_integration_dota2coach.cfg\"")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(Matchers.startsWith("\"Dota 2 Coach\"")));
    }

    @Test
    void semTokenAvisaQueFaltaConfigurar() throws Exception {
        when(recordings.configFile()).thenThrow(new RecordingNotConfiguredException());

        mvc.perform(get("/api/v1/gravacao/configuracao").with(player()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GSI_TOKEN_MISSING"));
    }
}
