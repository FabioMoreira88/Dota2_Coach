package com.dota2coach.api.dto.response;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.XRayEvolution;
import com.dota2coach.core.enums.FocusMetric;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;

/**
 * Um Raio-X completo.
 *
 * @param metrics números do Raio-X, no formato salvo (cresce sem migração)
 * @param markdown relatório como o jogador e a IA leram
 * @param diagnosis diagnóstico mais recente deste Raio-X, ou null
 * @param evolution este Raio-X comparado com o do último diagnóstico anterior (ou, sem diagnóstico, com o Raio-X
 *     anterior); null no primeiro Raio-X da conta
 * @param previousGoals metas do último diagnóstico anterior conferidas com este Raio-X; vazio sem diagnóstico anterior
 */
public record XRayDetailResponse(XRaySummaryResponse summary, JsonNode metrics, String markdown,
        DiagnosisResponse diagnosis, XRayEvolution evolution, List<FocusGoalCheck> previousGoals) {

    public XRayDetailResponse {
        previousGoals = previousGoals == null ? List.of() : List.copyOf(previousGoals);
    }

    /**
     * @param goals metas dos focos, na ordem do diagnóstico
     */
    public record DiagnosisResponse(Instant generatedAt, String provider, String model, String text,
            List<GoalResponse> goals) {}

    /**
     * @param heroName herói da meta, ou null quando vale para todas as partidas
     * @param baseline valor no Raio-X do diagnóstico, ou null
     */
    public record GoalResponse(int ordinal, String title, FocusMetric metric, String metricLabel, String heroName,
            Double baseline, double target, boolean higherIsBetter) {}
}
