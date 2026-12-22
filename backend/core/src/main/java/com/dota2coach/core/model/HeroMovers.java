package com.dota2coach.core.model;

import java.util.List;

/**
 * Heróis cuja vitória mais mudou: desde o patch anterior e nos últimos dias.
 *
 * @param patch patch atual
 * @param previousPatch patch comparado, ou nulo enquanto o app ainda não guardou números de um patch anterior
 * @param sincePatch heróis com partidas suficientes nos dois patches, do que mais subiu ao que mais caiu
 * @param thisWeek heróis com partidas suficientes, comparando o começo e o fim dos últimos dias
 */
public record HeroMovers(String patch, String previousPatch, List<Mover> sincePatch, List<Mover> thisWeek) {

    public HeroMovers {
        sincePatch = List.copyOf(sincePatch);
        thisWeek = List.copyOf(thisWeek);
    }

    /**
     * Um herói e a mudança na vitória.
     *
     * @param winRate vitória agora, de 0 a 1
     * @param previousWinRate vitória antes, de 0 a 1
     * @param games partidas na medição de agora
     */
    public record Mover(int heroId, double winRate, double previousWinRate, long games) {

        /** Diferença em pontos de fração (0,02 = 2 pontos percentuais). */
        public double delta() {
            return winRate - previousWinRate;
        }
    }
}
