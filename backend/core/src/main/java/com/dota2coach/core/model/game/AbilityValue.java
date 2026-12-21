package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Linha da tabela de uma skill ou item, como "Dano: 75 / 150 / 225".
 *
 * @param label título traduzido, sem os dois-pontos
 * @param values valor por nível
 * @param scepter valores com o Cetro de Aghanim, vazio quando não muda
 * @param shard valores com o Fragmento de Aghanim, vazio quando não muda
 */
public record AbilityValue(String name, String label, List<Double> values, boolean percent, List<Double> scepter,
        List<Double> shard) {}
