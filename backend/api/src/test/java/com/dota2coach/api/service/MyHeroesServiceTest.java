package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.MyHeroResponse;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.PlayerHeroesService;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.GameConstant;
import com.dota2coach.core.model.PlayerHero;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class MyHeroesServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-14T20:00:00Z");

    @Test
    void juntaNomeRankingEAnalisesFeitas() {
        PlayerHeroesService heroes = mock(PlayerHeroesService.class);
        GameConstantsService constants = mock(GameConstantsService.class);
        MeReadService read = mock(MeReadService.class);
        when(heroes.heroes(ACCOUNT)).thenReturn(List.of(
                new PlayerHero(35, 481, 241, NOW, 0.71), new PlayerHero(999, 3, 1, null, null)));
        when(constants.heroes()).thenReturn(List.of(new GameConstant(35, "sniper", "Sniper")));
        when(read.matchReviews(ACCOUNT)).thenReturn(List.of(
                new MatchReviewSummaryResponse(1, NOW, Position.MID, true, "Sniper", true, true),
                new MatchReviewSummaryResponse(2, NOW, Position.MID, true, "Sniper", false, false),
                new MatchReviewSummaryResponse(3, NOW, Position.MID, true, "Puck", true, false)));

        List<MyHeroResponse> list = new MyHeroesService(heroes, constants, read).heroes(ACCOUNT);

        assertThat(list).extracting(MyHeroResponse::heroId).containsExactly(35, 999);
        MyHeroResponse sniper = list.get(0);
        assertThat(sniper.heroName()).isEqualTo("Sniper");
        assertThat(sniper.winRate()).isEqualTo(0.501);
        assertThat(sniper.percentRank()).isEqualTo(0.71);
        assertThat(sniper.analyzed()).isEqualTo(2);
        assertThat(list.get(1).heroName()).isNull();
        assertThat(list.get(1).analyzed()).isZero();
    }
}
