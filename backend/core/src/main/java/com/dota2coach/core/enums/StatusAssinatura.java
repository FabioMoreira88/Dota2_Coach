package com.dota2coach.core.enums;

/** Situação da assinatura paga de uma conta. */
public enum StatusAssinatura {
    /** Paga e renovando. */
    ATIVA,
    /** O jogador cancelou a renovação; o plano vale até o fim do período pago. */
    CANCELADA,
    /** A cobrança da renovação falhou; o plano vale por alguns dias enquanto o pagamento é tentado de novo. */
    PAGAMENTO_PENDENTE,
    /** Acabou; a conta volta para o Grátis. */
    ENCERRADA
}
