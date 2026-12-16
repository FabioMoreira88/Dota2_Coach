package com.dota2coach.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Código que o app de gravação mostra, digitado pelo jogador no site (com ou sem traço). */
public record PairRequest(@NotBlank @Size(max = 20) String code) {}
