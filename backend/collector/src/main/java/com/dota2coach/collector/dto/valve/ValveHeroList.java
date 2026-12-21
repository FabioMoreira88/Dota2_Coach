package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** {@code data} de GET /datafeed/herolist: os heróis com o nome traduzido e a complexidade (1 a 3). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveHeroList(@JsonProperty("heroes") List<Hero> heroes) {

    /** Um herói da lista. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Hero(
            @JsonProperty("id") int id,
            @JsonProperty("name") String name,
            @JsonProperty("name_loc") String nameLoc,
            @JsonProperty("complexity") Integer complexity) {}
}
