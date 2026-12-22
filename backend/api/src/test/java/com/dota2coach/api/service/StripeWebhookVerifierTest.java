package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class StripeWebhookVerifierTest {

    private static final String SEGREDO = "whsec_teste";
    private static final Instant AGORA = Instant.ofEpochSecond(1_800_000_000L);
    private static final String CORPO = "{\"type\":\"customer.subscription.updated\"}";

    static String hex(String corpo, String segredo, long hora) {
        return HexFormat.of().formatHex(StripeWebhookVerifier.hmac(segredo, hora + "." + corpo));
    }

    static String cabecalho(String corpo, String segredo, long hora) {
        return "t=" + hora + ",v1=" + hex(corpo, segredo, hora);
    }

    @Test
    void aceitaAssinaturaCertaDentroDaTolerancia() {
        String h = cabecalho(CORPO, SEGREDO, AGORA.getEpochSecond() - 60);
        assertThatCode(() -> StripeWebhookVerifier.verificar(CORPO, h, SEGREDO, AGORA, 300)).doesNotThrowAnyException();
        // Mais de uma assinatura v1 (troca de segredo): basta uma bater.
        long hora = AGORA.getEpochSecond();
        String duas = "t=" + hora + ",v1=00ff,v1=" + hex(CORPO, SEGREDO, hora);
        assertThatCode(() -> StripeWebhookVerifier.verificar(CORPO, duas, SEGREDO, AGORA, 300))
                .doesNotThrowAnyException();
    }

    @Test
    void recusaCorpoAlteradoSegredoErradoAvisoVelhoECabecalhoQuebrado() {
        long hora = AGORA.getEpochSecond();
        assertInvalido(CORPO + " ", cabecalho(CORPO, SEGREDO, hora));
        assertInvalido(CORPO, cabecalho(CORPO, "outro", hora));
        assertInvalido(CORPO, cabecalho(CORPO, SEGREDO, hora - 301));
        assertInvalido(CORPO, null);
        assertInvalido(CORPO, "v1=abc");
        assertInvalido(CORPO, "t=x,v1=abc");
        assertInvalido(CORPO, "t=" + hora + ",v1=zz");
    }

    private static void assertInvalido(String corpo, String cabecalho) {
        assertThatThrownBy(() -> StripeWebhookVerifier.verificar(corpo, cabecalho, SEGREDO, AGORA, 300))
                .isInstanceOfSatisfying(CobrancaException.class,
                        e -> assertThat(e.reason())
                                .isEqualTo(CobrancaException.Reason.INVALID_SIGNATURE));
    }
}
