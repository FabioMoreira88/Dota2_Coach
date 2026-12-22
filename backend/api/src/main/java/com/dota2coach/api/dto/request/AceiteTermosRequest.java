package com.dota2coach.api.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Aceite dos termos de uso.
 *
 * @param versao versão dos termos que o jogador leu
 * @param maiorIdade se ele confirmou que tem 18 anos ou mais
 */
public record AceiteTermosRequest(@NotBlank String versao, boolean maiorIdade) {}
