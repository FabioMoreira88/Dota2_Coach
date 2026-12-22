package com.dota2coach.api.dto.request;

import com.dota2coach.api.service.AssinaturaService.Oferta;
import jakarta.validation.constraints.NotNull;

/** Qual oferta o jogador quer assinar. */
public record CheckoutRequest(@NotNull Oferta oferta) {}
