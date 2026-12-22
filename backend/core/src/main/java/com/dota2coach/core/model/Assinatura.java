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

    @Column(name = "inicio", nullable = false)
    private Instant inicio;

    /** Até quando o período pago vale; vazio é sem data de fim. */
    @Column(name = "fim_periodo")
    private Instant fimPeriodo;

    @Column(name = "renovacao_automatica", nullable = false)
    private boolean renovacaoAutomatica;

    @Column(name = "cancelada_em")
    private Instant canceladaEm;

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

    public void setIdExterno(String idExterno) {
        this.idExterno = idExterno;
    }

    public void mudarStatus(StatusAssinatura novo, Instant agora) {
        this.status = novo;
        this.atualizadaEm = agora;
    }
}
