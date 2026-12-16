package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.service.RecorderException;
import com.dota2coach.api.service.RecorderService;
import com.dota2coach.api.service.RecorderService.PairingResult;
import com.dota2coach.api.service.RecorderService.PairingStarted;
import com.dota2coach.api.service.RecorderService.PairingStatus;
import com.dota2coach.core.model.RecorderDevice;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** O app de gravação fala com a API sem sessão nem CSRF, só com o token dele. */
@WebMvcTest(RecorderController.class)
@Import(SecurityConfig.class)
class RecorderControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RecorderService recorder;

    @Test
    void pedeCodigoEPerguntaPeloPareamentoSemLogin() throws Exception {
        when(recorder.startPairing("PC da sala")).thenReturn(
                new PairingStarted("abc", "K7M2QX", Instant.parse("2026-12-15T22:10:00Z")));
        when(recorder.poll("abc")).thenReturn(new PairingResult(PairingStatus.PAIRED, "tok", 34839344L));

        mvc.perform(post("/api/v1/gravador/pareamento").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"deviceName\":\"PC da sala\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("K7M2QX"))
                .andExpect(jsonPath("$.pairingId").value("abc"));
        mvc.perform(get("/api/v1/gravador/pareamento/abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAIRED"))
                .andExpect(jsonPath("$.token").value("tok"));
    }

    @Test
    void sinalEEnvioUsamOTokenDoApp() throws Exception {
        mvc.perform(post("/api/v1/gravador/sinal").header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dotaConnected\":true,\"recordingMatchId\":8100000002}"))
                .andExpect(status().isNoContent());
        verify(recorder).signal("tok", true, 8100000002L, false);

        mvc.perform(put("/api/v1/gravador/partidas/8100000002").header("Authorization", "Bearer tok")
                        .contentType("application/gzip").content(new byte[] {31, -117}))
                .andExpect(status().isNoContent());
        verify(recorder).upload(eq("tok"), eq(8100000002L), any());
    }

    @Test
    void appAvisaQueFechouEDesconecta() throws Exception {
        mvc.perform(post("/api/v1/gravador/sinal").header("Authorization", "Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dotaConnected\":false,\"closing\":true}"))
                .andExpect(status().isNoContent());
        verify(recorder).signal("tok", false, null, true);

        mvc.perform(delete("/api/v1/gravador/eu").header("Authorization", "Bearer tok"))
                .andExpect(status().isNoContent());
        verify(recorder).revokeSelf("tok");
    }

    @Test
    void semTokenValidoDa401() throws Exception {
        when(recorder.authenticate(isNull())).thenThrow(
                new RecorderException(RecorderException.Reason.UNAUTHORIZED, "App de gravação não conectado."));

        mvc.perform(get("/api/v1/gravador/eu"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void euDevolveAContaDoToken() throws Exception {
        when(recorder.authenticate("tok")).thenReturn(new RecorderDevice(34839344L, "PC da sala", "h", Instant.now()));

        mvc.perform(get("/api/v1/gravador/eu").header("Authorization", "Bearer tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(34839344L))
                .andExpect(jsonPath("$.deviceName").value("PC da sala"));
        verify(recorder, never()).revoke(anyLong(), anyLong());
    }
}
