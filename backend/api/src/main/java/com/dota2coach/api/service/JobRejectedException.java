package com.dota2coach.api.service;

/** O job não pode começar agora; a mensagem vai para o jogador. */
public class JobRejectedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Por que o job foi recusado; cada motivo vira um status HTTP. */
    public enum Reason {
        POSITION_REQUIRED,
        ALREADY_RUNNING,
        AI_LIMIT_REACHED,
        XRAY_LIMIT_REACHED,
        AI_UNAVAILABLE
    }

    private final Reason reason;

    public JobRejectedException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
