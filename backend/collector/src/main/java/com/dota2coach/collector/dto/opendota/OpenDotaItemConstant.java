package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Valor de GET /constants/items (mapa de nome interno para item). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaItemConstant(
        @JsonProperty("id") int id,
        @JsonProperty("dname") String displayName,
        @JsonProperty("cost") Integer cost,
        @JsonProperty("created") Boolean created,
        @JsonProperty("components") List<String> components,
        @JsonProperty("qual") String quality) {

    public OpenDotaItemConstant(int id, String displayName, Integer cost, Boolean created, List<String> components) {
        this(id, displayName, cost, created, components, null);
    }
}
