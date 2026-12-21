package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;
import java.time.Instant;
import java.util.List;

/**
 * Um Raio-X da lista.
 *
 * @param diagnosed se o coach gerou diagnóstico para este Raio-X
 * @param highlights os números de destaque para a lista desenhar sem abrir o relatório; nulo se as métricas salvas
 *        não puderem ser lidas
 */
public record XRaySummaryResponse(long id, Instant collectedAt, Position position, int recentWindow,
        boolean diagnosed, Highlights highlights) {

    public XRaySummaryResponse(long id, Instant collectedAt, Position position, int recentWindow, boolean diagnosed) {
        this(id, collectedAt, position, recentWindow, diagnosed, null);
    }

    /**
     * Destaques do Raio-X.
     *
     * @param rankTier medalha vista no Raio-X
     * @param games partidas do recorte recente
     * @param wins vitórias do recorte recente
     * @param kda KDA médio das últimas partidas
     * @param goldPerMin ouro por minuto médio das últimas partidas
     * @param topHeroIds até três heróis mais jogados no recorte, do mais jogado para o menos
     */
    public record Highlights(Integer rankTier, Integer games, Integer wins, Double kda, Double goldPerMin,
            List<Integer> topHeroIds) {
        public Highlights {
            topHeroIds = topHeroIds == null ? List.of() : List.copyOf(topHeroIds);
        }
    }
}
