package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Herói na grade da aba Jogo.
 *
 * @param key nome interno sem o prefixo (ex.: "antimage"), usado nas imagens
 * @param primaryAttr "str", "agi", "int" ou "all"
 * @param attackType "Melee" ou "Ranged"
 * @param complexity 1 a 3, ou nulo quando a Valve não respondeu
 */
public record HeroCard(int id, String key, String name, String primaryAttr, String attackType, List<String> roles,
        Integer complexity) {}
