package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.MyHeroResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.MyHeroesService;
import com.dota2coach.collector.service.HeroComparisonService;
import com.dota2coach.core.model.game.HeroComparison;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Classificação dos heróis do jogador logado. */
@RestController
@Validated
@RequestMapping("/api/v1/me")
public class MyHeroesController {

    private final MyHeroesService heroes;
    private final HeroComparisonService comparison;

    public MyHeroesController(MyHeroesService heroes, HeroComparisonService comparison) {
        this.heroes = heroes;
        this.comparison = comparison;
    }

    @GetMapping("/herois")
    public List<MyHeroResponse> heroes(@AuthenticationPrincipal SteamPrincipal principal) {
        return heroes.heroes(principal.steamId().accountId());
    }

    /** Suas últimas partidas com o herói comparadas com quem joga ele em partidas públicas. */
    @GetMapping("/herois/{heroId}/comparacao")
    public HeroComparison comparison(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable @Positive int heroId) {
        return comparison.compare(principal.steamId().accountId(), heroId);
    }
}
