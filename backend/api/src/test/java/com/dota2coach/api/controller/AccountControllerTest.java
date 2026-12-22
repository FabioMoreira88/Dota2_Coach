package com.dota2coach.api.controller;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dota2coach.api.config.SecurityConfig;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AccountDeletionService;
import com.dota2coach.api.service.AssinaturaService;
import com.dota2coach.core.model.SteamId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(AccountController.class)
@Import(SecurityConfig.class)
class AccountControllerTest {

    private static final long ACCOUNT = 34839344L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AccountDeletionService deletion;

    @MockitoBean
    private AssinaturaService assinaturas;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(ACCOUNT).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void apagaAContaDoJogadorLogado() throws Exception {
        mvc.perform(delete("/api/v1/me/conta").with(player()).with(csrf())).andExpect(status().isNoContent());
        // A cobrança na Stripe para antes de apagar os dados.
        InOrder order = inOrder(assinaturas, deletion);
        order.verify(assinaturas).cancelarAoExcluirConta(ACCOUNT);
        order.verify(deletion).delete(ACCOUNT);
    }

    @Test
    void semCsrfNaoApaga() throws Exception {
        mvc.perform(delete("/api/v1/me/conta").with(player())).andExpect(status().isForbidden());
        verify(deletion, never()).delete(ArgumentMatchers.anyLong());
    }

    @Test
    void semLoginNaoApaga() throws Exception {
        mvc.perform(delete("/api/v1/me/conta").with(csrf())).andExpect(status().isUnauthorized());
    }
}
