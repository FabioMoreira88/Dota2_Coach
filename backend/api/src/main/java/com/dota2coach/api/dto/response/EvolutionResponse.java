package com.dota2coach.api.dto.response;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.core.enums.FocusMetric;
import java.time.Instant;
import java.util.List;

/**
 * Evolução do jogador ao longo do tempo, do mais antigo para o mais recente.
 *
 * @param xRays números de cada Raio-X (null quando o Raio-X não tem dado para calcular)
 * @param matchScores notas do coach por área em cada partida comentada (a versão mais recente do comentário)
 * @param goals metas dos diagnósticos, com o Raio-X em que cada uma foi atingida
 */
public record EvolutionResponse(List<XRayPoint> xRays, List<MatchScores> matchScores, List<GoalHistory> goals) {

    public record XRayPoint(
            long id,
            Instant collectedAt,
            Double winRate,
            Double goldPerMin,
            Double lastHitsAt10,
            Double deaths0to10,
            Double deaths10to20,
            Double deaths20to30,
            Double deaths30Plus,
            Double secondsDead,
            Double kda) {}

    public record MatchScores(
            long matchId, Instant scoredAt, Integer lane, Integer fights, Integer items, Integer vision,
            Integer survival) {}

    /**
     * @param reachedAt quando o primeiro Raio-X depois do diagnóstico atingiu a meta; null se ainda não atingiu
     * @param current valor no Raio-X mais recente depois do diagnóstico
     * @param status situação no Raio-X mais recente; null se ainda não há Raio-X depois do diagnóstico
     */
    public record GoalHistory(
            Instant diagnosedAt,
            int ordinal,
            String title,
            FocusMetric metric,
            String heroName,
            Double baseline,
            double target,
            Instant reachedAt,
            Double current,
            FocusGoalCheck.Status status) {}
}
