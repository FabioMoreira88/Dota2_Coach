package com.dota2coach.core.model;

import java.time.Instant;
import java.util.List;

/**
 * Meta do patch atual: escolhas e vitórias de cada herói por faixa de medalha e nos jogos profissionais.
 *
 * @param patch nome do patch atual (ex.: 7.40), ou nulo se a OpenDota não informar
 * @param patchDate quando o patch saiu, ou nulo se desconhecido
 * @param heroes um registro por herói
 */
public record CurrentMeta(String patch, Instant patchDate, List<HeroStats> heroes) {

    /** Faixas de medalha na ordem: Arauto, Guardião, Cruzado, Arconte, Lenda, Ancestral, Divino e Imortal. */
    public static final int BRACKETS = 8;

    public CurrentMeta {
        heroes = List.copyOf(heroes);
    }

    /**
     * Números de um herói.
     *
     * @param picks escolhas por faixa, da posição 0 (Arauto) à 7 (Imortal)
     * @param wins vitórias por faixa, na mesma ordem
     */
    public record HeroStats(
            int heroId, List<Integer> picks, List<Integer> wins, int proPick, int proWin, int proBan) {

        public HeroStats {
            picks = List.copyOf(picks);
            wins = List.copyOf(wins);
        }
    }
}
