package com.dota2coach.api.dto.request;

import com.dota2coach.core.enums.Plano;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Plano dado à mão pela administração.
 *
 * @param plano PRO ou FUNDADOR
 * @param dias por quantos dias, de 1 a 400
 */
public record ConcederPlanoRequest(@NotNull Plano plano, @Min(1) @Max(400) int dias) {}
