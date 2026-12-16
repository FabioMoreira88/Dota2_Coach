package com.dota2coach.api.dto.request;

import jakarta.validation.constraints.Size;

/** O app de gravação pede um código; {@code deviceName} é o nome do computador, para o jogador reconhecer. */
public record StartPairingRequest(@Size(max = 200) String deviceName) {}
