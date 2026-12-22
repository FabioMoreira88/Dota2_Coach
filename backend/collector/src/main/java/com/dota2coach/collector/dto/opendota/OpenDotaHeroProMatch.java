package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Item de GET /heroes/{id}/matches: uma partida profissional recente com o herói. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaHeroProMatch(
        @JsonProperty("match_id") long matchId,
        @JsonProperty("start_time") Long startTime,
        @JsonProperty("radiant_win") Boolean radiantWin,
        @JsonProperty("radiant") Boolean radiant,
        @JsonProperty("league_name") String leagueName,
        @JsonProperty("account_id") Long accountId) {}
