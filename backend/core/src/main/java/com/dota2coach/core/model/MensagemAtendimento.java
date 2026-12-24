package com.dota2coach.core.model;

import com.dota2coach.core.enums.StatusMensagem;
import com.dota2coach.core.enums.TipoMensagem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Uma mensagem do Fale conosco e a resposta, se já houver. */
@Entity
@Table(name = "mensagem_atendimento")
public class MensagemAtendimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoMensagem tipo;

    @Column(name = "texto", nullable = false, length = 2000)
    private String texto;

    /** Onde o jogador estava: página e navegador, anexados sozinhos. */
    @Column(name = "contexto", length = 500)
    private String contexto;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusMensagem status;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "resposta", length = 2000)
    private String resposta;

    @Column(name = "respondida_em")
    private Instant respondidaEm;

    protected MensagemAtendimento() {}

    public MensagemAtendimento(long accountId, TipoMensagem tipo, String texto, String contexto, Instant criadaEm) {
        this.accountId = accountId;
        this.tipo = tipo;
        this.texto = texto;
        this.contexto = contexto;
        this.status = StatusMensagem.NOVA;
        this.criadaEm = criadaEm;
    }

    public Long getId() {
        return id;
    }

    public long getAccountId() {
        return accountId;
    }

    public TipoMensagem getTipo() {
        return tipo;
    }

    public String getTexto() {
        return texto;
    }

    public String getContexto() {
        return contexto;
    }

    public StatusMensagem getStatus() {
        return status;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public String getResposta() {
        return resposta;
    }

    public Instant getRespondidaEm() {
        return respondidaEm;
    }

    public void responder(String texto, Instant em) {
        this.resposta = texto;
        this.respondidaEm = em;
        this.status = StatusMensagem.RESPONDIDA;
    }

    public void mudarStatus(StatusMensagem novo) {
        this.status = novo;
    }
}
