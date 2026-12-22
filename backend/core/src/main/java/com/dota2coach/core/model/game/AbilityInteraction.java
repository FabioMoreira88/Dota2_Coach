package com.dota2coach.core.model.game;

/**
 * Uma skill de herói e como ela se comporta contra imunidade a magia (BKB) e dissipação.
 *
 * @param key nome interno (ex.: "pudge_dismember"), usado na imagem
 * @param damageType "physical", "magical", "pure" ou nulo
 * @param piercesImmunity se atravessa imunidade a magia; nulo quando a Valve não diz
 * @param dispellable "strong" (só dissipação forte), "yes", "no" ou nulo
 */
public record AbilityInteraction(int heroId, String heroKey, String heroName, String key, String name,
        boolean ultimate, String damageType, Boolean piercesImmunity, String dispellable) {}
