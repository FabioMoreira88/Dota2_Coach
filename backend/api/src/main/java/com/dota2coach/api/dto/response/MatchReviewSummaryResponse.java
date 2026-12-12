package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;
import java.time.Instant;

/**
 * Uma partida analisada, na versão mais recente da análise.
 *
 * @param heroName herói jogado, ou null se a análise salva não traz
 * @param won resultado, ou null se a análise salva não traz
 * @param commented se o coach comentou esta versão da análise
 */
public record MatchReviewSummaryResponse(long matchId, Instant analyzedAt, Position position, boolean replayParsed,
        String heroName, Boolean won, boolean commented) {}
