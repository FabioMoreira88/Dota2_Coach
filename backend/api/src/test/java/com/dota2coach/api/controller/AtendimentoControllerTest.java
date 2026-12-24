package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AdminException;
import com.dota2coach.api.service.AdminService;
import com.dota2coach.api.service.AtendimentoException;
import com.dota2coach.api.service.AtendimentoService;
import com.dota2coach.core.enums.TipoMensagem;
import com.dota2coach.core.model.MensagemAtendimento;
import com.dota2coach.core.model.SteamId;
import java.time.Instant;
import java.util.List;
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

@WebMvcTest(AtendimentoController.class)
@Import(SecurityConfig.class)
class AtendimentoControllerTest {

    private static final long CONTA = 34839344L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AtendimentoService atendimento;

    @MockitoBean
    private AdminService admin;

    private static RequestPostProcessor conta(long accountId) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(accountId).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void enviaComAPaginaEONavegadorECobraLogin() throws Exception {
        MensagemAtendimento salva = new MensagemAtendimento(CONTA, TipoMensagem.BUG, "O botão não funciona", "ctx",
                Instant.parse("2026-12-24T15:00:00Z"));
        ReflectionTestUtils.setField(salva, "id", 7L);
        when(atendimento.enviar(eq(CONTA), eq(TipoMensagem.BUG), eq("O botão não funciona"), anyString()))
                .thenReturn(salva);

        mvc.perform(post("/api/v1/me/mensagens").with(conta(CONTA)).with(csrf())
                        .header("User-Agent", "Firefox").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"BUG\",\"texto\":\"O botão não funciona\",\"pagina\":\"/partidas\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("NOVA"));
        verify(atendimento).enviar(CONTA, TipoMensagem.BUG, "O botão não funciona",
                "Página: /partidas | Navegador: Firefox");

        mvc.perform(post("/api/v1/me/mensagens").with(conta(CONTA)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tipo\":\"BUG\",\"texto\":\"oi\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/me/mensagens")).andExpect(status().isUnauthorized());
    }

    @Test
    void limiteDoDiaDa429() throws Exception {
        when(atendimento.enviar(anyLong(), any(), anyString(), anyString())).thenThrow(new AtendimentoException(
                AtendimentoException.Reason.MESSAGE_LIMIT_REACHED, "Você já mandou 5 mensagens hoje."));

        mvc.perform(post("/api/v1/me/mensagens").with(conta(CONTA)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SUGESTAO\",\"texto\":\"Mais uma ideia boa\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("MESSAGE_LIMIT_REACHED"));
    }

    @Test
    void caixaDeEntradaSoParaAdmin() throws Exception {
        doThrow(new AdminException(AdminException.Reason.ADMIN_ONLY, "Página só para a administração."))
                .when(admin).exigirAdmin(5L);
        when(atendimento.caixa()).thenReturn(new AtendimentoService.Caixa(3, 1));

        mvc.perform(get("/api/v1/admin/mensagens").with(conta(5L))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/admin/mensagens/1/resposta").with(conta(5L)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"ok\"}"))
                .andExpect(status().isForbidden());
        verify(atendimento, never()).responder(anyLong(), anyLong(), anyString());
        mvc.perform(get("/api/v1/admin/mensagens/resumo").with(conta(CONTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.novas").value(3))
                .andExpect(jsonPath("$.atrasadas").value(1));
    }
}
