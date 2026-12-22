package com.dota2coach.api.service;

/** A cobrança não pôde seguir; o motivo vira um status HTTP e a mensagem vai para o jogador. */
public class CobrancaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Por que a cobrança parou. */
    public enum Reason {
        /** A Stripe não está configurada neste servidor. */
        BILLING_UNAVAILABLE,
        /** A conta já tem uma assinatura paga valendo. */
        ALREADY_SUBSCRIBED,
        /** A conta não tem assinatura na Stripe para gerenciar. */
        NO_SUBSCRIPTION,
        /** O aviso não veio da Stripe ou é antigo demais. */
        INVALID_SIGNATURE,
        /** Falta aceitar a versão atual dos termos de uso e confirmar os 18 anos. */
        TERMS_REQUIRED,
        /** O prazo do reembolso (direito de arrependimento) já passou ou a assinatura não tem pagamento. */
        REFUND_NOT_ALLOWED,
        /** A Stripe não respondeu ou recusou o pedido. */
        PROVIDER_ERROR
    }

    private final Reason reason;

    public CobrancaException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public CobrancaException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
