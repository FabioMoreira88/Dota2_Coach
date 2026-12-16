package com.dota2coach.api.service;

import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.analysis.metric.PositionSuggestion;
import com.dota2coach.api.dto.response.RecentMatchResponse;
import com.dota2coach.collector.service.RecentMatchService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Partidas recentes do jogador (OpenDota) marcando as que já têm análise no app. */
@Service
public class MyMatchesService {

    private final RecentMatchService recent;
    private final MeReadService read;
    private final GsiRecordingsService recordings;

    public MyMatchesService(RecentMatchService recent, MeReadService read, GsiRecordingsService recordings) {
        this.recent = recent;
        this.read = read;
        this.recordings = recordings;
    }

    public List<RecentMatchResponse> recentMatches(long accountId) {
        return recentMatches(accountId, 0);
    }

    /** Uma página de partidas (0 é a mais recente), com {@link RecentMatchService#LIMIT} por página. */
    public List<RecentMatchResponse> recentMatches(long accountId, int page) {
        Map<Long, MatchReviewSummaryResponse> reviews = read.matchReviews(accountId).stream()
                .collect(Collectors.toMap(MatchReviewSummaryResponse::matchId, Function.identity(), (a, b) -> a));
        Map<Integer, String> heroes = recent.heroNames();
        Set<Long> recorded = recordings.recordedMatchIds(accountId);
        return recent.recent(accountId, page).stream().map(m -> {
            MatchReviewSummaryResponse review = reviews.get(m.matchId());
            PositionSuggestion suggestion = PositionSuggestion.of(m).orElse(null);
            return new RecentMatchResponse(m.matchId(), m.startTime(), m.duration().toSeconds(), m.heroId(),
                    heroes.get(m.heroId()), m.won(), m.kills(), m.deaths(), m.assists(), m.ranked(), m.parsed(),
                    review != null, review != null && review.commented(), m.items(), m.neutralItem(),
                    suggestion == null ? null : suggestion.position(), suggestion == null ? null : suggestion.basis(),
                    recorded.contains(m.matchId()));
        }).toList();
    }
}
