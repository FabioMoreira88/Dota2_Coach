package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Só o que a build dos profissionais usa de GET /matches/{id}: ordem das skills e compras de cada jogador. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaMatchBuild(
        @JsonProperty("match_id") long matchId,
        @JsonProperty("start_time") Long startTime,
        @JsonProperty("duration") Integer duration,
        @JsonProperty("radiant_win") Boolean radiantWin,
        @JsonProperty("players") List<Player> players) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Player(
            @JsonProperty("account_id") Long accountId,
            @JsonProperty("hero_id") Integer heroId,
            @JsonProperty("isRadiant") Boolean radiant,
            @JsonProperty("name") String proName,
            @JsonProperty("personaname") String personaName,
            @JsonProperty("kills") Integer kills,
            @JsonProperty("deaths") Integer deaths,
            @JsonProperty("assists") Integer assists,
            @JsonProperty("ability_upgrades_arr") List<Integer> abilityUpgrades,
            @JsonProperty("purchase_log") List<OpenDotaMatchDetailResponse.Purchase> purchaseLog) {}
}
