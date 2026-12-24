package com.dota2coach.api.service;

/** Mensagem do Fale conosco recusada; o motivo vira um status HTTP e a mensagem vai para o jogador. */
public class AtendimentoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Por que foi recusada. */
    public enum Reason {
        /** Muitas mensagens da mesma conta no dia. */
        MESSAGE_LIMIT_REACHED,
        /** A mensagem não existe. */
        MESSAGE_NOT_FOUND
    }

    private final Reason reason;

    public AtendimentoException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
