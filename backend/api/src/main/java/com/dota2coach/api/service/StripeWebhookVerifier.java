package com.dota2coach.api.service;

import com.dota2coach.api.service.CobrancaException.Reason;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Confere se um aviso (webhook) veio mesmo da Stripe: o cabeçalho {@code Stripe-Signature} traz a hora ({@code t}) e
 * uma ou mais assinaturas ({@code v1}), que são o HMAC-SHA256 de "hora.corpo" com o segredo do webhook.
 */
public final class StripeWebhookVerifier {

    private StripeWebhookVerifier() {}

    public static void verificar(String corpo, String cabecalho, String segredo, Instant agora,
            long toleranciaSegundos) {
        if (cabecalho == null || cabecalho.isBlank()) {
            throw invalido();
        }
        Long hora = null;
        List<String> assinaturas = new ArrayList<>();
        for (String parte : cabecalho.split(",")) {
            String[] kv = parte.strip().split("=", 2);
            if (kv.length != 2) {
                continue;
            }
            if (kv[0].equals("t")) {
                try {
                    hora = Long.parseLong(kv[1]);
                } catch (NumberFormatException e) {
                    throw invalido();
                }
            } else if (kv[0].equals("v1")) {
                assinaturas.add(kv[1]);
            }
        }
        if (hora == null || assinaturas.isEmpty()) {
            throw invalido();
        }
        if (Math.abs(agora.getEpochSecond() - hora) > toleranciaSegundos) {
            throw invalido();
        }
        byte[] esperada = hmac(segredo, hora + "." + corpo);
        for (String assinatura : assinaturas) {
            byte[] recebida;
            try {
                recebida = HexFormat.of().parseHex(assinatura);
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (MessageDigest.isEqual(esperada, recebida)) {
                return;
            }
        }
        throw invalido();
    }

    static byte[] hmac(String segredo, String mensagem) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(mensagem.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 indisponível", e);
        }
    }

    private static CobrancaException invalido() {
        return new CobrancaException(Reason.INVALID_SIGNATURE, "Aviso sem assinatura válida da Stripe.");
    }
}
