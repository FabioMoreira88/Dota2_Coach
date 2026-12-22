package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AdminException;
import com.dota2coach.api.service.AdminService;
import com.dota2coach.api.service.AssinaturaService;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.model.SteamId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
class AdminControllerTest {

    private static final long ADMIN = 34839344L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AdminService admin;

    private static RequestPostProcessor conta(long accountId) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(accountId).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void quemNaoEAdminLeva403() throws Exception {
        doThrow(new AdminException(AdminException.Reason.ADMIN_ONLY, "Página só para a administração."))
                .when(admin).exigirAdmin(5L);

        mvc.perform(get("/api/v1/admin/resumo").with(conta(5L)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADMIN_ONLY"));
        mvc.perform(put("/api/v1/admin/contas/9/assinatura").with(conta(5L)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plano\":\"PRO\",\"dias\":30}"))
                .andExpect(status().isForbidden());
        verify(admin, never()).conceder(anyLong(), anyLong(), any(), anyInt());
        mvc.perform(get("/api/v1/admin/resumo")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminVeOResumoEDaPlano() throws Exception {
        when(admin.resumo()).thenReturn(new AdminService.Resumo(12, 40, 60, 1,
                Map.of("twitch-fulano", 7L)));
        when(admin.conceder(ADMIN, 9L, Plano.PRO, 30))
                .thenReturn(new AssinaturaService.Situacao(Plano.PRO, null, true, null, 60));

        mvc.perform(get("/api/v1/admin/resumo").with(conta(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundador").value(40))
                .andExpect(jsonPath("$.fundadorVagasRestantes").value(60))
                .andExpect(jsonPath("$.porOrigem.twitch-fulano").value(7));
        mvc.perform(put("/api/v1/admin/contas/9/assinatura").with(conta(ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plano\":\"PRO\",\"dias\":30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("PRO"));
        mvc.perform(put("/api/v1/admin/contas/9/assinatura").with(conta(ADMIN)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"plano\":\"PRO\",\"dias\":0}"))
                .andExpect(status().isBadRequest());
    }
}
