package com.dota2coach.api.dto.response;

/** Endereço para onde o navegador deve ir (página de pagamento ou portal da Stripe). */
public record RedirectResponse(String url) {}
