package com.dota2coach.api.controller;

import com.dota2coach.api.service.AssinaturaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Avisos (webhooks) da Stripe. Não tem sessão nem CSRF: a autenticidade vem da assinatura no cabeçalho
 * {@code Stripe-Signature}, conferida com o segredo do webhook. O corpo é lido como texto, sem converter, porque a
 * assinatura é sobre os bytes exatos.
 */
@RestController
@RequestMapping("/api/v1/stripe")
public class StripeWebhookController {

    private final AssinaturaService assinaturas;

    public StripeWebhookController(AssinaturaService assinaturas) {
        this.assinaturas = assinaturas;
    }

    @PostMapping(path = "/webhook", consumes = MediaType.ALL_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public void webhook(@RequestBody String corpo,
            @RequestHeader(name = "Stripe-Signature", required = false) String assinatura) {
        assinaturas.processarAviso(corpo, assinatura);
    }
}
