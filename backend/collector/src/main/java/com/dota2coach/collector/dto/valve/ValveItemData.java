package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** {@code data} de GET /datafeed/itemdata?item_id=N: uma lista com o item pedido. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveItemData(@JsonProperty("items") List<ValveAbility> items) {}
