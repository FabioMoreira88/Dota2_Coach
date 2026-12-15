package com.dota2coach.core.model;

import java.time.Instant;

/**
 * MMR antigo registrado pela OpenDota (a Valve deixou de expor o MMR; os dados costumam parar em 2019).
 *
 * @param solo MMR solo, ou null
 * @param party MMR em grupo, ou null
 */
public record MmrRating(Instant at, Integer solo, Integer party) {}
