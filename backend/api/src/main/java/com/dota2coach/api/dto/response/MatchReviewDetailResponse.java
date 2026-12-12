package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.ScoreArea;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;

/**
 * A análise mais recente de uma partida.
 *
 * @param metrics números da análise, no formato salvo
 * @param comment comentário mais recente do coach, ou null
 */
public record MatchReviewDetailResponse(MatchReviewSummaryResponse summary, JsonNode metrics, String markdown,
        CommentResponse comment) {

    /** @param scores notas por área tiradas do comentário */
    public record CommentResponse(Instant generatedAt, String provider, String model, String text,
            List<ScoreResponse> scores) {}

    public record ScoreResponse(ScoreArea area, int score, String reason) {}
}
