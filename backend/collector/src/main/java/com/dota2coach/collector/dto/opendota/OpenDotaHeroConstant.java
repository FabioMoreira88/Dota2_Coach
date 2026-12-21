package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Valor de GET /constants/heroes (mapa de id para herói). {@code name} é o nome interno, ex.: "npc_dota_hero_lina". */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaHeroConstant(
        @JsonProperty("id") int id,
        @JsonProperty("name") String name,
        @JsonProperty("localized_name") String localizedName,
        @JsonProperty("primary_attr") String primaryAttr,
        @JsonProperty("attack_type") String attackType,
        @JsonProperty("roles") List<String> roles) {

    public OpenDotaHeroConstant(int id, String name, String localizedName, String primaryAttr, List<String> roles) {
        this(id, name, localizedName, primaryAttr, null, roles);
    }
}
