package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;
import java.time.Instant;

/**
 * Um Raio-X da lista.
 *
 * @param diagnosed se o coach gerou diagnóstico para este Raio-X
 */
public record XRaySummaryResponse(long id, Instant collectedAt, Position position, int recentWindow,
        boolean diagnosed) {}
