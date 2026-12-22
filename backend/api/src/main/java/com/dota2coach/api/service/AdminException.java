package com.dota2coach.api.service;

/** Pedido da página /admin recusado; o motivo vira um status HTTP. */
public class AdminException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Por que o pedido foi recusado. */
    public enum Reason {
        /** A conta não está na lista de administração. */
        ADMIN_ONLY,
        /** Plano ou prazo inválido, ou nada para tirar. */
        INVALID_GRANT,
        /** A conta paga pela Stripe; o plano não pode ser trocado à mão. */
        PAID_SUBSCRIPTION
    }

    private final Reason reason;

    public AdminException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
