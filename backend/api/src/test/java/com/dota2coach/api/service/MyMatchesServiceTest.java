package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.RecentMatchResponse;
import com.dota2coach.collector.service.RecentMatchService;
import com.dota2coach.core.enums.GameMode;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.MatchRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MyMatchesServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-12T20:00:00Z");

    private static MatchRecord match(long id, boolean parsed) {
        return new MatchRecord(id, NOW, Duration.ofMinutes(41), 84, Side.RADIANT, true, GameMode.ALL_PICK, true, 1,
                false, 7, 3, 12, 500, 600, 200, 5, 24000, 2000, 0, Lane.MID_LANE, List.of(1, 116), 208, parsed);
    }

    @Test
    void marcaAsPartidasJaAnalisadasEComComentario() {
        RecentMatchService recent = mock(RecentMatchService.class);
        MeReadService read = mock(MeReadService.class);
        when(recent.recent(ACCOUNT, 0)).thenReturn(List.of(match(1, true), match(2, false), match(3, true)));
        when(recent.heroNames()).thenReturn(Map.of(84, "Ogre Magi"));
        GsiRecordingsService recordings = mock(GsiRecordingsService.class);
        when(recordings.recordedMatchIds(ACCOUNT)).thenReturn(Set.of(3L));
        when(read.matchReviews(ACCOUNT)).thenReturn(List.of(
                new MatchReviewSummaryResponse(1, NOW, Position.MID, true, "Ogre Magi", true, true),
                new MatchReviewSummaryResponse(2, NOW, Position.MID, false, "Ogre Magi", true, false)));

        List<RecentMatchResponse> matches = new MyMatchesService(recent, read, recordings).recentMatches(ACCOUNT);

        assertThat(matches).extracting(RecentMatchResponse::matchId).containsExactly(1L, 2L, 3L);
        assertThat(matches).extracting(RecentMatchResponse::analyzed).containsExactly(true, true, false);
        assertThat(matches).extracting(RecentMatchResponse::commented).containsExactly(true, false, false);
        assertThat(matches.get(1).replayParsed()).isFalse();
        assertThat(matches).extracting(RecentMatchResponse::recorded).containsExactly(false, false, true);
        assertThat(matches.get(0).heroName()).isEqualTo("Ogre Magi");
        assertThat(matches.get(0).durationSeconds()).isEqualTo(41 * 60);
        assertThat(matches.get(0).estimatedPosition()).as("meio").isEqualTo(Position.MID);
        assertThat(matches.get(0).estimatedBasis()).isEqualTo("meio");
        assertThat(matches.get(0).items()).containsExactly(1, 116);
        assertThat(matches.get(0).neutralItem()).isEqualTo(208);
    }
}
