package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.api.config.AppProperties;
import com.dota2coach.api.config.LancamentoProperties;
import com.dota2coach.api.config.PlanoProperties;
import com.dota2coach.api.config.StripeProperties;
import com.dota2coach.api.service.AssinaturaService.Oferta;
import com.dota2coach.api.service.CobrancaException.Reason;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AceiteTermosRepository;
import com.dota2coach.core.repository.AssinaturaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Assinatura pela Stripe com o banco de verdade (H2 com as migrações) e a Stripe trocada por um mock. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class AssinaturaServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-22T15:00:00Z");
    private static final long FIM = NOW.getEpochSecond() + 30L * 86_400;
    private static final String SEGREDO = "whsec_teste";
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private AssinaturaRepository assinaturas;

    @Autowired
    private AceiteTermosRepository aceites;

    private TermosService termos;

    private final StripeGateway stripe = mock(StripeGateway.class);
    private final List<String> avisos = new ArrayList<>();
    private AssinaturaService service;
    private PlanoService planos;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        termos = new TermosService(aceites, clock);
        termos.aceitar(ACCOUNT, TermosService.VERSAO, true);
        planos = new PlanoService(assinaturas, new PlanoProperties(null, null, null, null, null), clock);
        service = criar(new StripeProperties("sk_test_x", SEGREDO, null, "price_mensal", "price_anual",
                "price_fundador", null), clock);
    }

    private AssinaturaService criar(StripeProperties props, Clock clock) {
        return new AssinaturaService(assinaturas, planos, stripe, props,
                new AppProperties(null, "https://app.exemplo.com.br/"), termos,
                new LancamentoProperties(List.of(1L), 2), JSON, avisos::add, clock);
    }

    private static JsonNode sub(String status, boolean cancelaNoFim, String preco) throws Exception {
        return sub(status, cancelaNoFim, preco, NOW.getEpochSecond() - 86_400);
    }

    private static JsonNode sub(String status, boolean cancelaNoFim, String preco, long comeco) throws Exception {
        return JSON.readTree("""
                {"id":"sub_1","customer":"cus_1","status":"%s","cancel_at_period_end":%s,"canceled_at":null,
                 "start_date":%d,"metadata":{"account_id":"%d"},
                 "items":{"data":[{"price":{"id":"%s"},"current_period_end":%d}]}}"""
                .formatted(status, cancelaNoFim, comeco, ACCOUNT, preco, FIM));
    }

    private void aviso(String tipo, String objeto) {
        String corpo = "{\"type\":\"" + tipo + "\",\"data\":{\"object\":" + objeto + "}}";
        service.processarAviso(corpo, StripeWebhookVerifierTest.cabecalho(corpo, SEGREDO, NOW.getEpochSecond()));
    }

    @Test
    void checkoutAbreAPaginaDaStripeComOPrecoEAVolta() {
        when(stripe.criarCheckout(anyString(), anyLong(), any(), anyString(), anyString(), any()))
                .thenReturn("https://checkout.stripe.com/c/pay/cs_1");

        assertThat(service.checkout(ACCOUNT, Oferta.PRO_ANUAL)).isEqualTo("https://checkout.stripe.com/c/pay/cs_1");
        verify(stripe).criarCheckout(eq("price_anual"), eq(ACCOUNT), isNull(),
                eq("https://app.exemplo.com.br/assinatura?pagamento=ok"), eq("https://app.exemplo.com.br/assinatura"),
                isNull());
    }

    @Test
    void semAceitarOsTermosComOs18AnosNaoAbreOPagamento() {
        long nova = 999L;
        assertThatThrownBy(() -> service.checkout(nova, Oferta.PRO_MENSAL))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.TERMS_REQUIRED));
        assertThatThrownBy(() -> termos.aceitar(nova, TermosService.VERSAO, false))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.getMessage()).contains("18 anos"));
        assertThatThrownBy(() -> termos.aceitar(nova, "2020-01", true))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.getMessage()).contains("Os termos mudaram"));
        verify(stripe, never()).criarCheckout(anyString(), anyLong(), any(), anyString(), anyString(), any());

        termos.aceitar(nova, TermosService.VERSAO, true);
        assertThat(termos.aceitouAtual(nova)).isTrue();
        when(stripe.criarCheckout(anyString(), anyLong(), any(), anyString(), anyString(), any())).thenReturn("https://c");
        assertThat(service.checkout(nova, Oferta.PRO_MENSAL)).isEqualTo("https://c");
    }

    @Test
    void semAChaveACobrancaFicaDesligada() {
        AssinaturaService desligado = criar(new StripeProperties(null, null, null, null, null, null, null),
                Clock.fixed(NOW, ZoneOffset.UTC));

        assertThat(desligado.situacao(ACCOUNT).cobrancaLigada()).isFalse();
        assertThatThrownBy(() -> desligado.checkout(ACCOUNT, Oferta.PRO_MENSAL))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.BILLING_UNAVAILABLE));
        verify(stripe, never()).criarCheckout(anyString(), anyLong(), any(), anyString(), anyString(), any());
    }

    @Test
    void pagamentoConfirmadoLiberaOProAteOFimDoPeriodo() throws Exception {
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_mensal"));

        aviso("checkout.session.completed",
                "{\"subscription\":\"sub_1\",\"customer\":\"cus_1\",\"client_reference_id\":\"" + ACCOUNT + "\"}");

        Assinatura a = assinaturas.findById(ACCOUNT).orElseThrow();
        assertThat(a.getPlano()).isEqualTo(Plano.PRO);
        assertThat(a.getStatus()).isEqualTo(StatusAssinatura.ATIVA);
        assertThat(a.getProvedor()).isEqualTo("stripe");
        assertThat(a.getIdExterno()).isEqualTo("sub_1");
        assertThat(a.getClienteExterno()).isEqualTo("cus_1");
        assertThat(a.getPeriodicidade()).isEqualTo("MENSAL");
        assertThat(a.getFimPeriodo()).isEqualTo(Instant.ofEpochSecond(FIM));
        assertThat(a.isRenovacaoAutomatica()).isTrue();
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.PRO);
        // Aviso repetido da Stripe não repete o aviso no Telegram.
        aviso("customer.subscription.updated", sub("active", false, "price_mensal").toString());
        assertThat(avisos).containsExactly("💰 Nova assinatura: Pro mensal, conta 34839344.");

        // Quem já assina vai para o portal, não para uma segunda assinatura.
        assertThatThrownBy(() -> service.checkout(ACCOUNT, Oferta.PRO_MENSAL))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.ALREADY_SUBSCRIBED));
        when(stripe.criarPortal("cus_1", "https://app.exemplo.com.br/assinatura")).thenReturn("https://portal");
        assertThat(service.portal(ACCOUNT)).isEqualTo("https://portal");
    }

    @Test
    void cancelarARenovacaoMantemOProAteOFimEDepoisEncerra() throws Exception {
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", true, "price_anual"));
        aviso("customer.subscription.updated", sub("active", true, "price_anual").toString());

        Assinatura a = assinaturas.findById(ACCOUNT).orElseThrow();
        assertThat(a.getStatus()).isEqualTo(StatusAssinatura.CANCELADA);
        assertThat(a.isRenovacaoAutomatica()).isFalse();
        assertThat(a.getPeriodicidade()).isEqualTo("ANUAL");
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.PRO);

        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("canceled", false, "price_anual"));
        aviso("customer.subscription.deleted", "{\"id\":\"sub_1\",\"metadata\":{}}");

        assertThat(assinaturas.findById(ACCOUNT).orElseThrow().getStatus()).isEqualTo(StatusAssinatura.ENCERRADA);
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
        assertThat(avisos).containsExactly(
                "🚪 conta 34839344 cancelou a renovação do Pro anual. Vale até 21/01/2027.",
                "⏹️ A assinatura Pro anual da conta 34839344 acabou.");
    }

    @Test
    void avisoUsaOEstadoAtualDaStripeEPagamentoFalhoViraPendente() throws Exception {
        // O aviso diz "active", mas a Stripe agora diz "past_due": vale o que a Stripe diz agora.
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("past_due", false, "price_fundador"));
        aviso("customer.subscription.updated", sub("active", false, "price_fundador").toString());

        Assinatura a = assinaturas.findById(ACCOUNT).orElseThrow();
        assertThat(a.getPlano()).isEqualTo(Plano.FUNDADOR);
        assertThat(a.getStatus()).isEqualTo(StatusAssinatura.PAGAMENTO_PENDENTE);
        assertThat(avisos).containsExactly(
                "⚠️ O pagamento da conta 34839344 falhou (Fundador mensal). A Stripe tenta de novo sozinha.");
    }

    @Test
    void precoDesconhecidoEPrimeiroPagamentoIncompletoNaoMudamNada() throws Exception {
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_outro"));
        aviso("customer.subscription.created", sub("active", false, "price_outro").toString());
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("incomplete", false, "price_mensal"));
        aviso("customer.subscription.created", sub("incomplete", false, "price_mensal").toString());

        assertThat(assinaturas.findById(ACCOUNT)).isEmpty();
    }

    @Test
    void periodoNoFormatoAntigoDaApi() throws Exception {
        JsonNode antigo = JSON.readTree("""
                {"id":"sub_1","customer":"cus_1","status":"active","cancel_at_period_end":false,
                 "current_period_end":%d,"metadata":{"account_id":"%d"},
                 "items":{"data":[{"price":{"id":"price_mensal"}}]}}""".formatted(FIM, ACCOUNT));
        when(stripe.buscarAssinatura("sub_1")).thenReturn(antigo);
        aviso("customer.subscription.updated", antigo.toString());

        assertThat(assinaturas.findById(ACCOUNT).orElseThrow().getFimPeriodo()).isEqualTo(Instant.ofEpochSecond(FIM));
    }

    @Test
    void avisoSemAssinaturaValidaERecusado() {
        String corpo = "{\"type\":\"customer.subscription.updated\",\"data\":{\"object\":{\"id\":\"sub_1\"}}}";
        assertThatThrownBy(() -> service.processarAviso(corpo, "t=1,v1=00"))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.INVALID_SIGNATURE));
        verify(stripe, never()).buscarAssinatura(anyString());
    }

    @Test
    void excluirAContaCancelaNaStripeNaHora() throws Exception {
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_mensal"));
        aviso("customer.subscription.created", sub("active", false, "price_mensal").toString());

        service.cancelarAoExcluirConta(ACCOUNT);
        verify(stripe).cancelarAgora("sub_1");

        // Pro dado à mão não passa pela Stripe.
        service.cancelarAoExcluirConta(1L);
        assinaturas.save(new Assinatura(2L, Plano.PRO, "manual", NOW, null, false));
        service.cancelarAoExcluirConta(2L);
        verify(stripe).cancelarAgora(anyString());
    }

    @Test
    void desistirNosSeteDiasDevolveOPagamentoEVoltaParaOGratis() throws Exception {
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_mensal"));
        aviso("customer.subscription.created", sub("active", false, "price_mensal").toString());
        assertThat(service.situacao(ACCOUNT).reembolsoAte())
                .isEqualTo(Instant.ofEpochSecond(NOW.getEpochSecond() - 86_400).plusSeconds(7L * 86_400));
        when(stripe.reembolsarUltimoPagamento("cus_1")).thenReturn(true);

        service.reembolsar(ACCOUNT);

        verify(stripe).cancelarAgora("sub_1");
        verify(stripe).reembolsarUltimoPagamento("cus_1");
        Assinatura a = assinaturas.findById(ACCOUNT).orElseThrow();
        assertThat(a.getStatus()).isEqualTo(StatusAssinatura.ENCERRADA);
        assertThat(a.getReembolsadaEm()).isEqualTo(NOW);
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
        assertThat(service.situacao(ACCOUNT).reembolsoAte()).isNull();

        // Um aviso atrasado da mesma assinatura não devolve o Pro; uma assinatura nova, sim.
        aviso("customer.subscription.updated", sub("active", false, "price_mensal").toString());
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
        JsonNode nova = JSON.readTree(sub("active", false, "price_mensal").toString().replace("sub_1", "sub_2"));
        when(stripe.buscarAssinatura("sub_2")).thenReturn(nova);
        aviso("customer.subscription.created", nova.toString());
        assertThat(planos.planoAtual(ACCOUNT)).isEqualTo(Plano.PRO);
        assertThat(assinaturas.findById(ACCOUNT).orElseThrow().getReembolsadaEm()).isNull();
        assertThat(avisos).containsExactly("💰 Nova assinatura: Pro mensal, conta 34839344.",
                "↩️ Desistência nos 7 dias: conta 34839344 (Pro mensal). Pagamento devolvido.", "💰 Nova assinatura: Pro mensal, conta 34839344.");
    }

    @Test
    void depoisDosSeteDiasNaoReembolsa() throws Exception {
        JsonNode antiga = sub("active", false, "price_anual", NOW.getEpochSecond() - 8L * 86_400);
        when(stripe.buscarAssinatura("sub_1")).thenReturn(antiga);
        aviso("customer.subscription.updated", antiga.toString());

        assertThat(service.situacao(ACCOUNT).reembolsoAte()).isNull();
        assertThatThrownBy(() -> service.reembolsar(ACCOUNT))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.REFUND_NOT_ALLOWED));
        verify(stripe, never()).cancelarAgora(anyString());
        // Sem assinatura nenhuma, também não.
        assertThatThrownBy(() -> service.reembolsar(1L)).isInstanceOf(CobrancaException.class);
    }

    private void fundadorPago(long conta, String subId) {
        Assinatura a = new Assinatura(conta, Plano.FUNDADOR, "stripe", NOW, null, true);
        a.sincronizar(Plano.FUNDADOR, StatusAssinatura.ATIVA, "stripe", subId, "cus_" + conta, "MENSAL", NOW,
                NOW.plusSeconds(86_400), true, null, NOW);
        assinaturas.save(a);
    }

    @Test
    void fundadorSoEnquantoHouverVaga() {
        when(stripe.criarCheckout(anyString(), anyLong(), any(), anyString(), anyString(), any())).thenReturn("https://c");
        assertThat(service.situacao(ACCOUNT).fundadorVagasRestantes()).isEqualTo(2);
        assertThat(service.checkout(ACCOUNT, Oferta.FUNDADOR)).isEqualTo("https://c");
        verify(stripe).criarCheckout(eq("price_fundador"), eq(ACCOUNT), isNull(), anyString(), anyString(), isNull());

        fundadorPago(11L, "sub_11");
        fundadorPago(12L, "sub_12");
        assertThat(service.fundadorVagasRestantes()).isZero();
        assertThatThrownBy(() -> service.checkout(ACCOUNT, Oferta.FUNDADOR))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.getMessage()).contains("vagas de Fundador acabaram"));

        // Quem sai libera a vaga.
        Assinatura saiu = assinaturas.findById(12L).orElseThrow();
        saiu.mudarStatus(StatusAssinatura.ENCERRADA, NOW);
        assinaturas.save(saiu);
        assertThat(service.fundadorVagasRestantes()).isEqualTo(1);
    }

    @Test
    void adminDaETiraPlanoAMaoMasNaoMexeEmQuemPaga() throws Exception {
        AdminService admin = new AdminService(assinaturas, service, new LancamentoProperties(List.of(1L), 2),
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(admin.admin(1L)).isTrue();
        assertThatThrownBy(() -> admin.exigirAdmin(ACCOUNT))
                .isInstanceOfSatisfying(AdminException.class,
                        e -> assertThat(e.reason()).isEqualTo(AdminException.Reason.ADMIN_ONLY));

        admin.conceder(1L, 50L, Plano.PRO, 30);
        Assinatura dada = assinaturas.findById(50L).orElseThrow();
        assertThat(dada.getProvedor()).isEqualTo("manual");
        assertThat(dada.getFimPeriodo()).isEqualTo(NOW.plusSeconds(30L * 86_400));
        assertThat(planos.planoAtual(50L)).isEqualTo(Plano.PRO);
        assertThat(admin.resumo().pro()).isEqualTo(1);

        admin.revogar(1L, 50L);
        assertThat(planos.planoAtual(50L)).isEqualTo(Plano.GRATIS);

        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_mensal"));
        aviso("customer.subscription.created", sub("active", false, "price_mensal").toString());
        assertThatThrownBy(() -> admin.conceder(1L, ACCOUNT, Plano.FUNDADOR, 30))
                .isInstanceOfSatisfying(AdminException.class,
                        e -> assertThat(e.reason()).isEqualTo(AdminException.Reason.PAID_SUBSCRIPTION));
        assertThatThrownBy(() -> admin.revogar(1L, ACCOUNT)).isInstanceOf(AdminException.class);
        assertThatThrownBy(() -> admin.conceder(1L, 60L, Plano.GRATIS, 30)).isInstanceOf(AdminException.class);
    }

    @Test
    void guardaDeOndeOJogadorVeioEContaNoResumo() throws Exception {
        JsonNode comOrigem = JSON.readTree(sub("active", false, "price_mensal").toString()
                .replace("\"metadata\":{", "\"metadata\":{\"origem\":\"twitch-fulano\","));
        when(stripe.buscarAssinatura("sub_1")).thenReturn(comOrigem);
        aviso("customer.subscription.created", comOrigem.toString());
        // Um aviso sem a origem não apaga a que já estava.
        when(stripe.buscarAssinatura("sub_1")).thenReturn(sub("active", false, "price_mensal"));
        aviso("customer.subscription.updated", sub("active", false, "price_mensal").toString());
        assertThat(assinaturas.findById(ACCOUNT).orElseThrow().getOrigem()).isEqualTo("twitch-fulano");

        fundadorPago(11L, "sub_11");
        AdminService admin = new AdminService(assinaturas, service, new LancamentoProperties(List.of(1L), 2),
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(admin.resumo().porOrigem()).containsEntry("twitch-fulano", 1L).containsEntry("direto", 1L);
    }
}
