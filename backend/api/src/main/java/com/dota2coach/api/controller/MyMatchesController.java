package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.RecentMatchResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.MyMatchesService;
import com.dota2coach.collector.service.RecentMatchService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Partidas do jogador logado, lidas da OpenDota em páginas (com cache curto). */
@RestController
@Validated
@RequestMapping("/api/v1/me")
public class MyMatchesController {

    private final MyMatchesService matches;

    public MyMatchesController(MyMatchesService matches) {
        this.matches = matches;
    }

    /** Uma página de partidas; a 0 é a mais recente, cada uma com {@link RecentMatchService#LIMIT} partidas. */
    @GetMapping("/partidas")
    public List<RecentMatchResponse> recentMatches(@AuthenticationPrincipal SteamPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(RecentMatchService.MAX_PAGE) int pagina) {
        return matches.recentMatches(principal.steamId().accountId(), pagina);
    }
}
