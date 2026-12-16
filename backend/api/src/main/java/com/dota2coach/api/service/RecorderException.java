package com.dota2coach.api.service;

/** Pedido do app de gravação ou do pareamento recusado; cada motivo vira um status HTTP. */
public class RecorderException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Por que o pedido foi recusado. */
    public enum Reason {
        /** Token do app ausente, errado ou revogado. */
        UNAUTHORIZED,
        /** Código de pareamento inexistente ou expirado. */
        CODE_NOT_FOUND,
        /** Gravação inválida: não é gzip, é grande demais ou não é desta partida e conta. */
        INVALID_RECORDING,
        /** Aparelho não encontrado na conta. */
        DEVICE_NOT_FOUND
    }

    private final Reason reason;

    public RecorderException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
