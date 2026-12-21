package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Habilidade, talento ou item do datafeed da Valve (os itens usam o mesmo formato). Os textos trazem marcação
 * (HTML simples) e variáveis como {@code %duration%} e {@code {s:bonus_damage}}, que vêm de {@code special_values}.
 * {@code behavior} é uma máscara de bits que às vezes vem como texto.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveAbility(
        @JsonProperty("id") int id,
        @JsonProperty("name") String name,
        @JsonProperty("name_loc") String nameLoc,
        @JsonProperty("desc_loc") String descLoc,
        @JsonProperty("lore_loc") String loreLoc,
        @JsonProperty("notes_loc") List<String> notesLoc,
        @JsonProperty("shard_loc") String shardLoc,
        @JsonProperty("scepter_loc") String scepterLoc,
        @JsonProperty("type") int type,
        @JsonProperty("behavior") String behavior,
        @JsonProperty("damage") int damage,
        @JsonProperty("immunity") int immunity,
        @JsonProperty("dispellable") int dispellable,
        @JsonProperty("max_level") int maxLevel,
        @JsonProperty("cast_ranges") List<Double> castRanges,
        @JsonProperty("cooldowns") List<Double> cooldowns,
        @JsonProperty("mana_costs") List<Double> manaCosts,
        @JsonProperty("health_costs") List<Double> healthCosts,
        @JsonProperty("special_values") List<SpecialValue> specialValues,
        @JsonProperty("ability_has_scepter") boolean hasScepter,
        @JsonProperty("ability_has_shard") boolean hasShard,
        @JsonProperty("ability_is_granted_by_scepter") boolean grantedByScepter,
        @JsonProperty("ability_is_granted_by_shard") boolean grantedByShard,
        @JsonProperty("ability_is_innate") boolean innate,
        @JsonProperty("item_cost") Integer itemCost,
        @JsonProperty("item_neutral_tier") Long itemNeutralTier,
        @JsonProperty("item_quality") Integer itemQuality) {

    /** Valor usado no texto e na tabela da habilidade, por nível. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SpecialValue(
            @JsonProperty("name") String name,
            @JsonProperty("values_float") List<Double> values,
            @JsonProperty("is_percentage") boolean percentage,
            @JsonProperty("heading_loc") String headingLoc,
            @JsonProperty("bonuses") List<Bonus> bonuses,
            @JsonProperty("values_shard") List<Double> valuesShard,
            @JsonProperty("values_scepter") List<Double> valuesScepter) {}

    /** Quanto um talento soma a um valor da habilidade. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Bonus(
            @JsonProperty("name") String name,
            @JsonProperty("value") double value,
            @JsonProperty("operation") int operation) {}
}
