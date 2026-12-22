package com.dota2coach.core.model.game;

import java.util.List;

/**
 * As partidas recentes do jogador com um herói comparadas com quem joga o herói em partidas públicas.
 *
 * @param games quantas partidas do jogador entraram na média
 */
public record HeroComparison(int heroId, int games, List<Metric> metrics) {

    /**
     * Uma métrica por minuto.
     *
     * @param key chave da OpenDota, ex.: "gold_per_min"
     * @param higherIsBetter falso para mortes
     * @param yours média do jogador
     * @param percentile em que percentil (0 a 1) a média do jogador cai
     * @param curve pontos da distribuição pública, do percentil 10% ao 99%
     */
    public record Metric(String key, String label, boolean higherIsBetter, double yours, double percentile,
            List<Point> curve) {}

    /** Valor da métrica num percentil (0 a 1). */
    public record Point(double percentile, double value) {}
}
