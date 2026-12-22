package com.dota2coach.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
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
import com.dota2coach.api.service.AssinaturaService;
import com.dota2coach.api.service.AssinaturaService.Oferta;
import com.dota2coach.api.service.CobrancaException;
import com.dota2coach.api.service.TermosService;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.AceiteTermos;
import com.dota2coach.core.model.Assinatura;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({AssinaturaController.class, StripeWebhookController.class, TermosController.class})
@Import(SecurityConfig.class)
class AssinaturaControllerTest {

    private static final long ACCOUNT = 34839344L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AssinaturaService assinaturas;

    @MockitoBean
    private TermosService termos;

    private static RequestPostProcessor player() {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(
                new SteamPrincipal(SteamId.fromAccountId(ACCOUNT).steamId64()), null,
                List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))));
    }

    @Test
    void mostraASituacaoDaAssinatura() throws Exception {
        Assinatura a = new Assinatura(ACCOUNT, Plano.PRO, "stripe", Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2027-01-01T00:00:00Z"), true);
        a.sincronizar(Plano.PRO, StatusAssinatura.ATIVA, "stripe", "sub_1", "cus_1", "MENSAL", null,
                Instant.parse("2027-01-01T00:00:00Z"), true, null, Instant.parse("2026-12-01T00:00:00Z"));
        when(assinaturas.situacao(ACCOUNT)).thenReturn(new AssinaturaService.Situacao(Plano.PRO, a, true, Instant.parse("2026-12-08T00:00:00Z"), 37));

        mvc.perform(get("/api/v1/me/assinatura").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plan").value("PRO"))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.periodicidade").value("MENSAL"))
                .andExpect(jsonPath("$.fimPeriodo").value("2027-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.renovacaoAutomatica").value(true))
                .andExpect(jsonPath("$.gerenciavel").value(true))
                .andExpect(jsonPath("$.reembolsoAte").value("2026-12-08T00:00:00Z"))
                .andExpect(jsonPath("$.reembolsada").value(false))
                .andExpect(jsonPath("$.fundadorVagasRestantes").value(37));
        mvc.perform(get("/api/v1/me/assinatura")).andExpect(status().isUnauthorized());
    }

    @Test
    void checkoutDevolveOEnderecoDaStripeEPedeCsrf() throws Exception {
        when(assinaturas.checkout(ACCOUNT, Oferta.PRO_MENSAL, null)).thenReturn("https://checkout.stripe.com/cs_1");

        mvc.perform(post("/api/v1/me/assinatura/checkout").with(player()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"oferta\":\"PRO_MENSAL\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/me/assinatura/checkout").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oferta\":\"PRO_MENSAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://checkout.stripe.com/cs_1"));
        // O código de origem vai junto; fora do formato, é recusado.
        when(assinaturas.checkout(ACCOUNT, Oferta.PRO_ANUAL, "twitch-fulano")).thenReturn("https://c/2");
        mvc.perform(post("/api/v1/me/assinatura/checkout").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oferta\":\"PRO_ANUAL\",\"origem\":\"twitch-fulano\"}"))
                .andExpect(jsonPath("$.url").value("https://c/2"));
        mvc.perform(post("/api/v1/me/assinatura/checkout").with(player()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oferta\":\"PRO_ANUAL\",\"origem\":\"<script>\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reembolsoForaDoPrazoDa409() throws Exception {
        doThrow(new CobrancaException(CobrancaException.Reason.REFUND_NOT_ALLOWED, "O reembolso vale nos 7 dias."))
                .when(assinaturas).reembolsar(ACCOUNT);

        mvc.perform(post("/api/v1/me/assinatura/reembolso").with(player()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REFUND_NOT_ALLOWED"));
    }

    @Test
    void aceitaOsTermosComA18Anos() throws Exception {
        when(termos.aceitar(ACCOUNT, TermosService.VERSAO, true)).thenReturn(
                new AceiteTermos(ACCOUNT, TermosService.VERSAO, true, Instant.parse("2026-12-22T15:00:00Z")));

        mvc.perform(post("/api/v1/me/termos").with(player()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versao\":\"" + TermosService.VERSAO + "\",\"maiorIdade\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aceitouAtual").value(true))
                .andExpect(jsonPath("$.versaoAtual").value(TermosService.VERSAO));
        mvc.perform(get("/api/v1/me/termos").with(player()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aceitouAtual").value(false));
    }

    @Test
    void cobrancaDesligadaDa503() throws Exception {
        when(assinaturas.portal(ACCOUNT)).thenThrow(new CobrancaException(
                CobrancaException.Reason.BILLING_UNAVAILABLE, "A assinatura ainda não está disponível."));

        mvc.perform(post("/api/v1/me/assinatura/portal").with(player()).with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("BILLING_UNAVAILABLE"));
    }

    @Test
    void avisoDaStripeEntraSemSessaoNemCsrfMasPrecisaDeAssinatura() throws Exception {
        mvc.perform(post("/api/v1/stripe/webhook").contentType(MediaType.APPLICATION_JSON)
                        .header("Stripe-Signature", "t=1,v1=ab").content("{\"type\":\"x\"}"))
                .andExpect(status().isOk());
        verify(assinaturas).processarAviso("{\"type\":\"x\"}", "t=1,v1=ab");

        doThrow(new CobrancaException(CobrancaException.Reason.INVALID_SIGNATURE, "Aviso sem assinatura válida."))
                .when(assinaturas).processarAviso(anyString(), isNull());
        mvc.perform(post("/api/v1/stripe/webhook").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verify(assinaturas, never()).checkout(anyLong(), any());
    }
}
