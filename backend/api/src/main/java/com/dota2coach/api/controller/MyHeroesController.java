package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.MyHeroResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.MyHeroesService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Classificação dos heróis do jogador logado. */
@RestController
@RequestMapping("/api/v1/me")
public class MyHeroesController {

    private final MyHeroesService heroes;

    public MyHeroesController(MyHeroesService heroes) {
        this.heroes = heroes;
    }

    @GetMapping("/herois")
    public List<MyHeroResponse> heroes(@AuthenticationPrincipal SteamPrincipal principal) {
        return heroes.heroes(principal.steamId().accountId());
    }
}
