package com.dota2coach.api.service;

import com.dota2coach.api.config.AppProperties;
import com.dota2coach.api.config.LancamentoProperties;
import com.dota2coach.api.config.StripeProperties;
import com.dota2coach.api.service.CobrancaException.Reason;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AssinaturaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Assinatura paga pela Stripe: abre a página de pagamento e o portal de gerenciamento, e mantém a tabela
 * {@code assinatura} igual à Stripe a partir dos avisos (webhooks) dela. A Stripe cuida da renovação automática, dos
 * recibos, das novas tentativas quando o cartão falha e dos e-mails de aviso.
 */
@Service
public class AssinaturaService {

    static final String PROVEDOR = PlanoService.PROVEDOR_PAGO;
    private static final Logger log = LoggerFactory.getLogger(AssinaturaService.class);

    /** O que dá para assinar pela página de pagamento. */
    public enum Oferta {
        PRO_MENSAL,
        PRO_ANUAL,
        /** Preço menor para os primeiros assinantes, enquanto houver vaga. */
        FUNDADOR
    }

    /** Situação da assinatura para a tela "Minha assinatura". */
    public record Situacao(Plano plano, Assinatura assinatura, boolean cobrancaLigada, Instant reembolsoAte,
            long fundadorVagasRestantes) {}

    private final AssinaturaRepository assinaturas;
    private final PlanoService planos;
    private final StripeGateway stripe;
    private final StripeProperties properties;
    private final AppProperties app;
    private final TermosService termos;
    private final LancamentoProperties lancamento;
    private final ObjectMapper json;
    private final Avisos avisos;
    private final Clock clock;

    public AssinaturaService(AssinaturaRepository assinaturas, PlanoService planos, StripeGateway stripe,
            StripeProperties properties, AppProperties app, TermosService termos, LancamentoProperties lancamento,
            ObjectMapper json, Avisos avisos, Clock clock) {
        this.assinaturas = assinaturas;
        this.planos = planos;
        this.stripe = stripe;
        this.properties = properties;
        this.app = app;
        this.termos = termos;
        this.lancamento = lancamento;
        this.json = json;
        this.avisos = avisos;
        this.clock = clock;
    }

    public Situacao situacao(long accountId) {
        return new Situacao(planos.planoAtual(accountId), assinaturas.findById(accountId).orElse(null),
                properties.ligada(), properties.ligada() ? reembolsoAte(accountId).orElse(null) : null,
                properties.ligada() && !properties.precoFundador().isEmpty() ? fundadorVagasRestantes() : 0);
    }

    /** Vagas de Fundador livres: as assinaturas pagas de Fundador que ainda não acabaram ocupam uma cada. */
    public long fundadorVagasRestantes() {
        long ocupadas = assinaturas.countByPlanoAndProvedorAndStatusNot(Plano.FUNDADOR, PROVEDOR,
                StatusAssinatura.ENCERRADA);
        return Math.max(0, lancamento.fundadorVagas() - ocupadas);
    }

    /** Endereço da página de pagamento da Stripe para a oferta escolhida. */
    public String checkout(long accountId, Oferta oferta) {
        return checkout(accountId, oferta, null);
    }

    /**
     * Endereço da página de pagamento, guardando de onde o jogador veio.
     *
     * @param origem código do link de indicação ou da campanha (já validado), ou null
     */
    public String checkout(long accountId, Oferta oferta, String origem) {
        exigirLigada();
        Optional<Assinatura> atual = assinaturas.findById(accountId);
        if (planos.planoAtual(accountId) != Plano.GRATIS) {
            throw new CobrancaException(Reason.ALREADY_SUBSCRIBED,
                    "Você já tem o plano " + planos.planoAtual(accountId).nome()
                            + ". Para mudar, use \"Gerenciar assinatura\".");
        }
        if (!termos.aceitouAtual(accountId)) {
            throw new CobrancaException(Reason.TERMS_REQUIRED,
                    "Antes de assinar, confirme que tem 18 anos ou mais e aceite os termos de uso.");
        }
        String preco = switch (oferta) {
            case PRO_MENSAL -> properties.precoProMensal();
            case PRO_ANUAL -> properties.precoProAnual();
            case FUNDADOR -> fundadorVagasRestantes() > 0 ? properties.precoFundador() : "";
        };
        if (preco.isEmpty()) {
            throw new CobrancaException(Reason.BILLING_UNAVAILABLE, oferta == Oferta.FUNDADOR
                    ? "As vagas de Fundador acabaram. O Pro continua disponível."
                    : "Esse plano ainda não está à venda.");
        }
        String cliente = atual.map(Assinatura::getClienteExterno).orElse(null);
        String volta = app.frontendUrl() + "/assinatura";
        return stripe.criarCheckout(preco, accountId, cliente, volta + "?pagamento=ok", volta, origem);
    }

    /** Endereço do portal da Stripe, onde o jogador troca o cartão, vê faturas e cancela a renovação. */
    public String portal(long accountId) {
        exigirLigada();
        String cliente = assinaturas.findById(accountId).map(Assinatura::getClienteExterno)
                .orElseThrow(() -> new CobrancaException(Reason.NO_SUBSCRIPTION,
                        "Você ainda não tem uma assinatura paga para gerenciar."));
        return stripe.criarPortal(cliente, app.frontendUrl() + "/assinatura");
    }

    /**
     * Trata um aviso da Stripe. Só confere a assinatura do aviso e qual assinatura ele cita; o estado vem sempre de
     * uma consulta nova à Stripe, então avisos repetidos ou fora de ordem não estragam nada.
     */
    @Transactional
    public void processarAviso(String corpo, String assinaturaCabecalho) {
        exigirLigada();
        StripeWebhookVerifier.verificar(corpo, assinaturaCabecalho, properties.webhookSecret(), clock.instant(),
                properties.toleranciaSegundos());
        JsonNode evento;
        try {
            evento = json.readTree(corpo);
        } catch (JsonProcessingException e) {
            throw new CobrancaException(Reason.INVALID_SIGNATURE, "Aviso da Stripe ilegível.", e);
        }
        String tipo = evento.path("type").asText();
        JsonNode objeto = evento.path("data").path("object");
        switch (tipo) {
            case "checkout.session.completed" -> {
                String assinaturaId = objeto.path("subscription").asText("");
                Long conta = conta(objeto.path("client_reference_id").asText(""));
                if (!assinaturaId.isEmpty() && conta != null) {
                    sincronizar(conta, stripe.buscarAssinatura(assinaturaId));
                }
            }
            case "customer.subscription.created", "customer.subscription.updated",
                    "customer.subscription.deleted" -> {
                String assinaturaId = objeto.path("id").asText("");
                Long conta = conta(objeto.path("metadata").path("account_id").asText(""));
                if (conta == null) {
                    conta = assinaturas.findByIdExterno(assinaturaId).map(Assinatura::getAccountId).orElse(null);
                }
                if (conta != null) {
                    sincronizar(conta, stripe.buscarAssinatura(assinaturaId));
                } else {
                    log.warn("Stripe: aviso {} da assinatura {} sem conta conhecida.", tipo, assinaturaId);
                }
            }
            default -> log.debug("Stripe: aviso {} ignorado.", tipo);
        }
    }

    /**
     * Até quando o jogador pode desistir com o dinheiro de volta (direito de arrependimento, 7 dias do primeiro
     * pagamento). Vazio se não pode.
     */
    public Optional<Instant> reembolsoAte(long accountId) {
        return planos.primeiraSemana(accountId).map(PlanoService.PrimeiraSemana::ate)
                .filter(ate -> assinaturas.findById(accountId)
                        .filter(a -> a.getReembolsadaEm() == null && a.getIdExterno() != null
                                && a.getClienteExterno() != null)
                        .isPresent());
    }

    /**
     * Direito de arrependimento: devolve o pagamento inteiro e encerra a assinatura na hora. A conta volta para o
     * Grátis.
     */
    @Transactional
    public void reembolsar(long accountId) {
        exigirLigada();
        if (reembolsoAte(accountId).isEmpty()) {
            throw new CobrancaException(Reason.REFUND_NOT_ALLOWED, "O reembolso vale nos "
                    + planos.limitesPrimeiraSemana().dias() + " primeiros dias da assinatura. Para parar a"
                    + " renovação, use \"Gerenciar assinatura\".");
        }
        Assinatura a = assinaturas.findById(accountId).orElseThrow();
        // Primeiro para a cobrança, depois devolve: se a devolução falhar, ninguém é cobrado de novo.
        stripe.cancelarAgora(a.getIdExterno());
        boolean devolvido = stripe.reembolsarUltimoPagamento(a.getClienteExterno());
        a.reembolsar(clock.instant());
        assinaturas.save(a);
        log.info("Stripe: conta {} desistiu da assinatura {} (pagamento devolvido: {}).", accountId,
                a.getIdExterno(), devolvido);
        avisos.enviar("↩️ Desistência nos 7 dias: conta " + accountId + " (" + nomePlano(a.getPlano(),
                a.getPeriodicidade()) + "). " + (devolvido ? "Pagamento devolvido."
                        : "A devolução não passou: confira no painel da Stripe."));
    }

    /** Ao excluir a conta, para a cobrança na Stripe na hora, para ninguém pagar por uma conta que não existe. */
    public void cancelarAoExcluirConta(long accountId) {
        assinaturas.findById(accountId)
                .filter(a -> PROVEDOR.equals(a.getProvedor()) && a.getIdExterno() != null)
                .filter(a -> a.getStatus() != StatusAssinatura.ENCERRADA)
                .ifPresent(a -> {
                    stripe.cancelarAgora(a.getIdExterno());
                    log.info("Stripe: assinatura {} cancelada porque a conta {} foi excluída.", a.getIdExterno(),
                            accountId);
                });
    }

    void sincronizar(long accountId, JsonNode sub) {
        JsonNode item = sub.path("items").path("data").path(0);
        String preco = item.path("price").path("id").asText("");
        Plano plano;
        String periodicidade;
        if (preco.equals(properties.precoProMensal())) {
            plano = Plano.PRO;
            periodicidade = "MENSAL";
        } else if (preco.equals(properties.precoProAnual())) {
            plano = Plano.PRO;
            periodicidade = "ANUAL";
        } else if (!properties.precoFundador().isEmpty() && preco.equals(properties.precoFundador())) {
            plano = Plano.FUNDADOR;
            periodicidade = "MENSAL";
        } else {
            log.warn("Stripe: assinatura {} com preço desconhecido {}; nada mudou.", sub.path("id").asText(), preco);
            return;
        }
        boolean cancelaNoFim = sub.path("cancel_at_period_end").asBoolean(false);
        StatusAssinatura status = switch (sub.path("status").asText("")) {
            case "active", "trialing" -> cancelaNoFim ? StatusAssinatura.CANCELADA : StatusAssinatura.ATIVA;
            case "past_due", "unpaid" -> StatusAssinatura.PAGAMENTO_PENDENTE;
            case "canceled", "incomplete_expired" -> StatusAssinatura.ENCERRADA;
            default -> null;
        };
        if (status == null) {
            // "incomplete": o primeiro pagamento ainda não passou; espera o próximo aviso.
            return;
        }
        // Nas versões novas da API o fim do período fica no item; nas antigas, na assinatura.
        long fim = item.path("current_period_end").asLong(sub.path("current_period_end").asLong(0));
        long canceladaEm = sub.path("canceled_at").asLong(0);
        long comeco = sub.path("start_date").asLong(0);
        Instant agora = clock.instant();
        Assinatura a = assinaturas.findById(accountId)
                .orElseGet(() -> new Assinatura(accountId, plano, PROVEDOR, agora, null, true));
        if (a.getReembolsadaEm() != null && sub.path("id").asText().equals(a.getIdExterno())) {
            // Reembolsada: o cancelamento já foi feito aqui; um aviso atrasado não devolve o plano.
            return;
        }
        // Só compara com a mesma assinatura da Stripe; uma nova (ou a primeira) conta como nova.
        StatusAssinatura antes = PROVEDOR.equals(a.getProvedor()) && sub.path("id").asText().equals(a.getIdExterno())
                ? a.getStatus() : null;
        a.sincronizar(plano, status, PROVEDOR, sub.path("id").asText(), sub.path("customer").asText(null),
                periodicidade, comeco > 0 ? Instant.ofEpochSecond(comeco) : null,
                fim > 0 ? Instant.ofEpochSecond(fim) : null,
                status == StatusAssinatura.ATIVA || status == StatusAssinatura.PAGAMENTO_PENDENTE,
                canceladaEm > 0 ? Instant.ofEpochSecond(canceladaEm) : null, agora);
        a.registrarOrigem(sub.path("metadata").path("origem").asText(null));
        assinaturas.save(a);
        log.info("Stripe: conta {} agora com {} ({}).", accountId, plano, status);
        avisar(a, antes);
    }

    /** Aviso para a administração quando a assinatura muda de situação. */
    private void avisar(Assinatura a, StatusAssinatura antes) {
        if (a.getStatus() == antes) {
            return;
        }
        String plano = nomePlano(a.getPlano(), a.getPeriodicidade());
        String conta = "conta " + a.getAccountId();
        String texto = switch (a.getStatus()) {
            case ATIVA -> antes == null || antes == StatusAssinatura.ENCERRADA
                    ? "💰 Nova assinatura: " + plano + ", " + conta
                            + (a.getOrigem() == null ? "" : ", origem " + a.getOrigem()) + "."
                    : antes == StatusAssinatura.CANCELADA ? "🔁 " + conta + " voltou a renovar o " + plano + "."
                            : "✅ O pagamento da " + conta + " voltou a passar (" + plano + ").";
            case CANCELADA -> "🚪 " + conta + " cancelou a renovação do " + plano + ". Vale até "
                    + data(a.getFimPeriodo()) + ".";
            case PAGAMENTO_PENDENTE -> "⚠️ O pagamento da " + conta + " falhou (" + plano
                    + "). A Stripe tenta de novo sozinha.";
            case ENCERRADA -> antes == null ? null : "⏹️ A assinatura " + plano + " da " + conta + " acabou.";
        };
        if (texto != null) {
            avisos.enviar(texto);
        }
    }

    private static String nomePlano(Plano plano, String periodicidade) {
        String nome = plano == Plano.FUNDADOR ? "Fundador" : "Pro";
        return periodicidade == null ? nome : nome + " " + periodicidade.toLowerCase(Locale.ROOT);
    }

    private static String data(Instant instante) {
        return instante == null ? "o fim do período"
                : DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("America/Sao_Paulo")).format(instante);
    }

    private void exigirLigada() {
        if (!properties.ligada()) {
            throw new CobrancaException(Reason.BILLING_UNAVAILABLE,
                    "A assinatura ainda não está disponível. Volte em breve.");
        }
    }

    private static Long conta(String texto) {
        try {
            long id = Long.parseLong(texto);
            return id > 0 ? id : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
