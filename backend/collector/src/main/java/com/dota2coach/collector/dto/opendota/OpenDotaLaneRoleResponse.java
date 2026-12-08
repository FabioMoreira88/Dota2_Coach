package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Item de GET /scenarios/laneRoles: partidas e vitórias de um herói numa rota (1 segura, 2 meio, 3 difícil, 4
 * selva) numa faixa de duração ({@code time}, em segundos). A OpenDota manda partidas e vitórias como texto.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaLaneRoleResponse(
        @JsonProperty("hero_id") Integer heroId,
        @JsonProperty("lane_role") Integer laneRole,
        Integer time,
        Integer games,
        Integer wins) {}
