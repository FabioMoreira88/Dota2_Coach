package com.dota2coach.core.model;

import java.util.List;

/**
 * Itens mais comprados num herói nas partidas públicas, por fase do jogo.
 *
 * @param phases fases na ordem do jogo: START (início), EARLY (até ~10 min), MID (até ~25 min) e LATE
 */
public record HeroItemBuild(int heroId, List<Phase> phases) {

    public HeroItemBuild {
        phases = List.copyOf(phases);
    }

    /** Fase do jogo com os itens mais comprados, do mais comprado para o menos. */
    public record Phase(String phase, List<ItemCount> items) {

        public Phase {
            items = List.copyOf(items);
        }
    }

    /** Um item e quantas vezes foi comprado nas partidas da amostra. */
    public record ItemCount(int itemId, int purchases) {}
}
