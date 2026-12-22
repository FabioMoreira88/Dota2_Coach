package com.dota2coach.api.dto.request;

import com.dota2coach.api.service.AssinaturaService.Oferta;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Qual oferta o jogador quer assinar.
 *
 * @param origem código do link de indicação ou da campanha de onde ele veio (letras minúsculas, números, - e _)
 */
public record CheckoutRequest(@NotNull Oferta oferta, @Pattern(regexp = "[a-z0-9_-]{1,40}") String origem) {}
