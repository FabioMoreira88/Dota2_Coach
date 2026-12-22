package com.dota2coach.core.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Última versão dos termos de uso que a conta aceitou, com a confirmação de que o jogador tem 18 anos ou mais. */
@Entity
@Table(name = "aceite_termos")
public class AceiteTermos {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "versao", nullable = false, length = 20)
    private String versao;

    @Column(name = "maior_idade", nullable = false)
    private boolean maiorIdade;

    @Column(name = "aceito_em", nullable = false)
    private Instant aceitoEm;

    protected AceiteTermos() {}

    public AceiteTermos(long accountId, String versao, boolean maiorIdade, Instant aceitoEm) {
        this.accountId = accountId;
        this.versao = versao;
        this.maiorIdade = maiorIdade;
        this.aceitoEm = aceitoEm;
    }

    public long getAccountId() {
        return accountId;
    }

    public String getVersao() {
        return versao;
    }

    public boolean isMaiorIdade() {
        return maiorIdade;
    }

    public Instant getAceitoEm() {
        return aceitoEm;
    }

    /** Aceite de uma versão nova (ou o mesmo aceite de novo). */
    public void aceitar(String novaVersao, boolean maior, Instant em) {
        this.versao = novaVersao;
        this.maiorIdade = maior;
        this.aceitoEm = em;
    }
}
