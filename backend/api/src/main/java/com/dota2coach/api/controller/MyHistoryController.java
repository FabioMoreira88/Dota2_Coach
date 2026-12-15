package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.EvolutionResponse;
import com.dota2coach.api.dto.response.MatchReviewDetailResponse;
import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.PainelResponse;
import com.dota2coach.api.dto.response.RankHistoryResponse;
import com.dota2coach.api.dto.response.XRayDetailResponse;
import com.dota2coach.api.dto.response.XRaySummaryResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.EvolutionService;
import com.dota2coach.api.service.MeReadService;
import com.dota2coach.api.service.RankHistoryService;
import com.dota2coach.core.exception.ResourceNotFoundException;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Painel, Raio-X e partidas analisadas do jogador logado. Só leitura: nada aqui gasta com IA ou OpenDota. */
@Validated
@RestController
@RequestMapping("/api/v1/me")
public class MyHistoryController {

    private final MeReadService read;
    private final EvolutionService evolution;
    private final RankHistoryService rankHistory;

    public MyHistoryController(MeReadService read, EvolutionService evolution, RankHistoryService rankHistory) {
        this.read = read;
        this.evolution = evolution;
        this.rankHistory = rankHistory;
    }

    /** Medalha de cada momento conhecido (cada troca) e o MMR antigo da OpenDota, quando há. */
    @GetMapping("/classificacao")
    public RankHistoryResponse rankHistory(@AuthenticationPrincipal SteamPrincipal principal) {
        return rankHistory.history(principal.steamId().accountId());
    }

    /** Séries dos Raio-X, notas por partida e histórico das metas, para os gráficos. */
    @GetMapping("/evolucao")
    public EvolutionResponse evolution(@AuthenticationPrincipal SteamPrincipal principal) {
        return evolution.evolution(accountId(principal));
    }

    @GetMapping("/painel")
    public PainelResponse painel(@AuthenticationPrincipal SteamPrincipal principal) {
        return read.painel(accountId(principal));
    }

    @GetMapping("/raio-x")
    public List<XRaySummaryResponse> xRays(@AuthenticationPrincipal SteamPrincipal principal) {
        return read.xRays(accountId(principal));
    }

    @GetMapping("/raio-x/{id}")
    public XRayDetailResponse xRay(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable @Positive long id) {
        return read.xRay(accountId(principal), id)
                .orElseThrow(() -> new ResourceNotFoundException("Raio-X não encontrado."));
    }

    @GetMapping("/partidas/analises")
    public List<MatchReviewSummaryResponse> matchReviews(@AuthenticationPrincipal SteamPrincipal principal) {
        return read.matchReviews(accountId(principal));
    }

    @GetMapping("/partidas/{matchId}/analise")
    public MatchReviewDetailResponse matchReview(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable @Positive long matchId) {
        return read.matchReview(accountId(principal), matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Esta partida ainda não foi analisada."));
    }

    private static long accountId(SteamPrincipal principal) {
        return principal.steamId().accountId();
    }
}
