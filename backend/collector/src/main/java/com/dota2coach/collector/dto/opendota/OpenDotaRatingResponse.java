package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/** Item de GET /players/{account_id}/ratings: MMR antigo, quando a conta o expunha. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaRatingResponse(
        @JsonProperty("match_id") Long matchId,
        @JsonProperty("solo_competitive_rank") Integer soloCompetitiveRank,
        @JsonProperty("competitive_rank") Integer competitiveRank,
        @JsonProperty("time") Instant time) {}
