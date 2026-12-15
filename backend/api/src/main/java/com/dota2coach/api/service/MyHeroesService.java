package com.dota2coach.api.service;

import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.MyHeroResponse;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.PlayerHeroesService;
import com.dota2coach.core.model.GameConstant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Classificação dos heróis do jogador: partidas, vitórias, ranking da OpenDota e análises feitas no app. */
@Service
public class MyHeroesService {

    private final PlayerHeroesService heroes;
    private final GameConstantsService constants;
    private final MeReadService read;

    public MyHeroesService(PlayerHeroesService heroes, GameConstantsService constants, MeReadService read) {
        this.heroes = heroes;
        this.constants = constants;
        this.read = read;
    }

    public List<MyHeroResponse> heroes(long accountId) {
        Map<Integer, String> names = constants.heroes().stream()
                .collect(Collectors.toMap(GameConstant::id, GameConstant::name, (a, b) -> a));
        Map<String, Long> analyzed = read.matchReviews(accountId).stream()
                .map(MatchReviewSummaryResponse::heroName)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return heroes.heroes(accountId).stream().map(h -> {
            String name = names.get(h.heroId());
            return new MyHeroResponse(h.heroId(), name, h.games(), h.wins(), Math.round(h.winRate() * 10_000) / 10_000.0,
                    h.lastPlayed(), h.percentRank(), name == null ? 0 : analyzed.getOrDefault(name, 0L).intValue());
        }).toList();
    }
}
