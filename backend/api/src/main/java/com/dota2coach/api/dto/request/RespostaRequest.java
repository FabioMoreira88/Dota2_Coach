package com.dota2coach.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Resposta da administração a uma mensagem do Fale conosco. */
public record RespostaRequest(@NotBlank @Size(max = 2000) String texto) {}
