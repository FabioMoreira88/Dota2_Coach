package com.dota2coach.collector.dto.opendota;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Item de GET /constants/patch: um patch do jogo, com a data em que saiu (ISO-8601). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenDotaPatchConstant(String name, String date, Integer id) {}
