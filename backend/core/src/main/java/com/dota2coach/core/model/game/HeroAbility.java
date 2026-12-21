package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Skill de um herói, com os textos em português e os números por nível.
 *
 * @param key nome interno (ex.: "antimage_blink"), usado na imagem e no vídeo
 * @param damageType "physical", "magical", "pure" ou nulo
 * @param piercesImmunity se atravessa imunidade a magia; nulo quando não se aplica
 * @param dispellable "strong" (só dissipação forte), "yes", "no" ou nulo
 * @param selfDamage se a skill custa vida ou machuca o próprio herói
 */
public record HeroAbility(
        int id, String key, String name, String description, String lore, List<String> notes, String scepter,
        String shard, boolean ultimate, boolean innate, boolean passive, String damageType, Boolean piercesImmunity,
        String dispellable, int maxLevel, List<Double> cooldowns, List<Double> manaCosts, List<Double> healthCosts,
        List<Double> castRanges, boolean selfDamage, boolean hasScepter, boolean hasShard, boolean grantedByScepter,
        boolean grantedByShard, List<AbilityValue> values) {}
