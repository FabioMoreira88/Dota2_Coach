package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** {@code data} de GET /datafeed/herodata?hero_id=N: uma lista com o herói pedido. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveHeroData(@JsonProperty("heroes") List<Hero> heroes) {

    /** O herói com atributos base, skills e talentos, com os textos no idioma pedido. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Hero(
            @JsonProperty("id") int id,
            @JsonProperty("name") String name,
            @JsonProperty("name_loc") String nameLoc,
            @JsonProperty("hype_loc") String hypeLoc,
            @JsonProperty("npe_desc_loc") String npeDescLoc,
            @JsonProperty("complexity") Integer complexity,
            @JsonProperty("role_levels") List<Integer> roleLevels,
            @JsonProperty("str_base") double strBase,
            @JsonProperty("str_gain") double strGain,
            @JsonProperty("agi_base") double agiBase,
            @JsonProperty("agi_gain") double agiGain,
            @JsonProperty("int_base") double intBase,
            @JsonProperty("int_gain") double intGain,
            @JsonProperty("damage_min") double damageMin,
            @JsonProperty("damage_max") double damageMax,
            @JsonProperty("attack_rate") double attackRate,
            @JsonProperty("attack_range") double attackRange,
            @JsonProperty("projectile_speed") double projectileSpeed,
            @JsonProperty("armor") double armor,
            @JsonProperty("magic_resistance") double magicResistance,
            @JsonProperty("movement_speed") double movementSpeed,
            @JsonProperty("turn_rate") double turnRate,
            @JsonProperty("sight_range_day") double sightRangeDay,
            @JsonProperty("sight_range_night") double sightRangeNight,
            @JsonProperty("max_health") double maxHealth,
            @JsonProperty("health_regen") double healthRegen,
            @JsonProperty("max_mana") double maxMana,
            @JsonProperty("mana_regen") double manaRegen,
            @JsonProperty("abilities") List<ValveAbility> abilities,
            @JsonProperty("talents") List<ValveAbility> talents) {}
}
