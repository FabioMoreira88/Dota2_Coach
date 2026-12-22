package com.dota2coach.core.model;

import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Assinatura de uma conta: uma linha por conta, com o plano pago, a situação e até quando o período pago vale. Sem
 * linha, a conta está no Grátis.
 */
@Entity
@Table(name = "assinatura")
public class Assinatura {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "plano", nullable = false, length = 20)
    private Plano plano;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private StatusAssinatura status;

    /** Quem cobra (por exemplo "stripe"), ou "manual" para Pro dado pelo admin. */
    @Column(name = "provedor", nullable = false, length = 20)
    private String provedor;

    /** Id da assinatura no provedor de pagamento. */
    @Column(name = "id_externo", length = 100)
    private String idExterno;

    /** Cliente no provedor de pagamento, para abrir a página de gerenciamento dele. */
    @Column(name = "cliente_externo", length = 100)
    private String clienteExterno;

    /** MENSAL ou ANUAL; vazio no Pro dado à mão. */
    @Column(name = "periodicidade", length = 10)
    private String periodicidade;

    @Column(name = "inicio", nullable = false)
    private Instant inicio;

    /** Até quando o período pago vale; vazio é sem data de fim. */
    @Column(name = "fim_periodo")
    private Instant fimPeriodo;

    @Column(name = "renovacao_automatica", nullable = false)
    private boolean renovacaoAutomatica;

    @Column(name = "cancelada_em")
    private Instant canceladaEm;

    /** Código do link de indicação ou da campanha de onde o jogador veio, se veio de um. */
    @Column(name = "origem", length = 40)
    private String origem;

    /** Quando o pagamento foi devolvido pelo direito de arrependimento; vazio se nunca foi. */
    @Column(name = "reembolsada_em")
    private Instant reembolsadaEm;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm;

    protected Assinatura() {}

    public Assinatura(long accountId, Plano plano, String provedor, Instant inicio, Instant fimPeriodo,
            boolean renovacaoAutomatica) {
        this.accountId = accountId;
        this.plano = plano;
        this.status = StatusAssinatura.ATIVA;
        this.provedor = provedor;
        this.inicio = inicio;
        this.fimPeriodo = fimPeriodo;
        this.renovacaoAutomatica = renovacaoAutomatica;
        this.atualizadaEm = inicio;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Plano getPlano() {
        return plano;
    }

    public StatusAssinatura getStatus() {
        return status;
    }

    public String getProvedor() {
        return provedor;
    }

    public String getIdExterno() {
        return idExterno;
    }

    public Instant getInicio() {
        return inicio;
    }

    public Instant getFimPeriodo() {
        return fimPeriodo;
    }

    public boolean isRenovacaoAutomatica() {
        return renovacaoAutomatica;
    }

    public Instant getCanceladaEm() {
        return canceladaEm;
    }

    public Instant getAtualizadaEm() {
        return atualizadaEm;
    }

    public String getClienteExterno() {
        return clienteExterno;
    }

    public String getOrigem() {
        return origem;
    }

    /** Guarda de onde o jogador veio; sem código, mantém o que já estava. */
    public void registrarOrigem(String codigo) {
        if (codigo != null && !codigo.isBlank()) {
            this.origem = codigo;
        }
    }

    public Instant getReembolsadaEm() {
        return reembolsadaEm;
    }

    public String getPeriodicidade() {
        return periodicidade;
    }

    public void setIdExterno(String idExterno) {
        this.idExterno = idExterno;
    }

    /**
     * Copia o estado que o provedor de pagamento informou. O provedor é a fonte da verdade: cada aviso dele traz a
     * assinatura inteira, então aplicar o mesmo aviso duas vezes não muda nada. Uma assinatura nova (outro id)
     * começa sem reembolso.
     *
     * @param inicio quando a assinatura começou no provedor (o primeiro pagamento); null mantém o que já estava
     */
    public void sincronizar(Plano plano, StatusAssinatura status, String provedor, String idExterno,
            String clienteExterno, String periodicidade, Instant inicio, Instant fimPeriodo,
            boolean renovacaoAutomatica, Instant canceladaEm, Instant agora) {
        if (idExterno != null && !idExterno.equals(this.idExterno)) {
            this.reembolsadaEm = null;
        }
        if (inicio != null) {
            this.inicio = inicio;
        }
        this.plano = plano;
        this.status = status;
        this.provedor = provedor;
        this.idExterno = idExterno;
        this.clienteExterno = clienteExterno;
        this.periodicidade = periodicidade;
        this.fimPeriodo = fimPeriodo;
        this.renovacaoAutomatica = renovacaoAutomatica;
        this.canceladaEm = canceladaEm;
        this.atualizadaEm = agora;
    }

    /**
     * Plano dado à mão pelo admin (testes, parceiros, compensação), sem cobrança e sem renovação.
     *
     * @param fim até quando vale
     */
    public void concederManual(Plano novoPlano, Instant fim, Instant agora) {
        this.plano = novoPlano;
        this.status = StatusAssinatura.ATIVA;
        this.provedor = "manual";
        this.idExterno = null;
        this.periodicidade = null;
        this.inicio = agora;
        this.fimPeriodo = fim;
        this.renovacaoAutomatica = false;
        this.canceladaEm = null;
        this.reembolsadaEm = null;
        this.atualizadaEm = agora;
    }

    /** Pagamento devolvido e assinatura encerrada na hora (direito de arrependimento). */
    public void reembolsar(Instant agora) {
        this.reembolsadaEm = agora;
        this.status = StatusAssinatura.ENCERRADA;
        this.renovacaoAutomatica = false;
        this.canceladaEm = agora;
        this.fimPeriodo = agora;
        this.atualizadaEm = agora;
    }

    public void mudarStatus(StatusAssinatura novo, Instant agora) {
        this.status = novo;
        this.atualizadaEm = agora;
    }
}
