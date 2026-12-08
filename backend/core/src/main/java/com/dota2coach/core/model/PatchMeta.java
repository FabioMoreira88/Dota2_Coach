package com.dota2coach.core.model;

import com.dota2coach.core.enums.Lane;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/**
 * Meta do patch atual, para preparar o pool de heróis fora da partida.
 *
 * @param patch nome do patch atual (ex.: "7.39"), ou nulo se a OpenDota não respondeu
 * @param patchSince quando o patch saiu, ou nulo
 * @param byLane escolhas e vitórias de cada herói em cada rota (segura, meio, difícil), em partidas públicas
 *     recentes com replay analisado, pelo id do herói
 * @param enemyMatchups confrontos dos heróis inimigos contra quem o jogador mais perde, pelo id desse inimigo
 */
public record PatchMeta(
        String patch,
        Instant patchSince,
        Map<Lane, Map<Integer, HeroMeta.PickWin>> byLane,
        Map<Integer, HeroMatchups> enemyMatchups) {

    public static final PatchMeta EMPTY = new PatchMeta(null, null, Map.of(), Map.of());

    public PatchMeta {
        Map<Lane, Map<Integer, HeroMeta.PickWin>> lanes = new EnumMap<>(Lane.class);
        if (byLane != null) {
            byLane.forEach((lane, heroes) -> lanes.put(lane, Map.copyOf(heroes)));
        }
        byLane = lanes.isEmpty() ? Map.of() : Map.copyOf(lanes);
        enemyMatchups = enemyMatchups == null ? Map.of() : Map.copyOf(enemyMatchups);
    }

    /** Escolhas e vitórias do herói na rota; {@link HeroMeta.PickWin#NONE} sem dados. */
    public HeroMeta.PickWin inLane(Lane lane, int heroId) {
        return byLane.getOrDefault(lane, Map.of()).getOrDefault(heroId, HeroMeta.PickWin.NONE);
    }
}
