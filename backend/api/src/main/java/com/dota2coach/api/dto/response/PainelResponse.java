package com.dota2coach.api.dto.response;

import com.dota2coach.analysis.evolution.AreaTrend;
import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.core.enums.Position;
import java.time.Instant;
import java.util.List;

/**
 * Tela inicial do jogador logado.
 *
 * @param position posição principal informada, ou null se ainda não escolheu
 * @param latestXRay Raio-X mais recente, ou null sem nenhum
 * @param diagnosedAt quando saiu o diagnóstico dos focos atuais, ou null sem diagnóstico
 * @param goals metas dos focos atuais conferidas com o Raio-X mais recente
 * @param areaTrends notas por área das partidas comentadas
 * @param recentReviews últimas partidas analisadas, da mais recente para a mais antiga
 */
public record PainelResponse(Position position, XRaySummaryResponse latestXRay, Instant diagnosedAt,
        List<FocusGoalCheck> goals, List<AreaTrend> areaTrends, List<MatchReviewSummaryResponse> recentReviews) {}
