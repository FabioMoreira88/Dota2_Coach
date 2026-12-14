package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Item de GET /players/{account_id}/rankings: como o jogador se compara aos outros jogadores do mesmo herói.
 *
 * @param percentRank fração (0 a 1) dos jogadores do herói que o jogador supera
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaHeroRankingResponse(
        @JsonProperty("hero_id") int heroId,
        @JsonProperty("score") Double score,
        @JsonProperty("percent_rank") Double percentRank) {}
