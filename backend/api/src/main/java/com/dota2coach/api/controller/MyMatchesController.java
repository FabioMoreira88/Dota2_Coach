package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.RecentMatchResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.MyMatchesService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Partidas recentes do jogador logado, lidas da OpenDota (com cache curto). */
@RestController
@RequestMapping("/api/v1/me")
public class MyMatchesController {

    private final MyMatchesService matches;

    public MyMatchesController(MyMatchesService matches) {
        this.matches = matches;
    }

    @GetMapping("/partidas")
    public List<RecentMatchResponse> recentMatches(@AuthenticationPrincipal SteamPrincipal principal) {
        return matches.recentMatches(principal.steamId().accountId());
    }
}
