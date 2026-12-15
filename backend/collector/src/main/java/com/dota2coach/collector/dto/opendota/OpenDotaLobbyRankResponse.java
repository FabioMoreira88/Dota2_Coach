package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Item de GET /players/{account_id}/matches pedindo só a data e a medalha média da partida.
 *
 * @param averageRank medalha média dos jogadores da partida no formato rank_tier (ex.: 53), ou null quando a
 *     OpenDota não sabe
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaLobbyRankResponse(
        @JsonProperty("start_time") long startTime, @JsonProperty("average_rank") Integer averageRank) {}
