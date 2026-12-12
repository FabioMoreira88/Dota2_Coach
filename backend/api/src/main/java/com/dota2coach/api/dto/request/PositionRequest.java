package com.dota2coach.api.dto.request;

import com.dota2coach.core.enums.Position;
import jakarta.validation.constraints.NotNull;

/** Posição principal escolhida pelo jogador. */
public record PositionRequest(@NotNull Position position) {}
