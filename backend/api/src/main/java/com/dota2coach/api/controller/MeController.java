package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.PositionRequest;
import com.dota2coach.api.dto.response.MeResponse;
import com.dota2coach.api.mapper.PlayerSummaryMapper;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.RankHistoryService;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.core.exception.PlayerNotFoundException;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.service.PlayerProfileService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dados do jogador logado. */
@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private static final Logger log = LoggerFactory.getLogger(MeController.class);

    private final PlayerDataService playerDataService;
    private final PlayerSummaryMapper mapper;
    private final PlayerProfileService profiles;
    private final RankHistoryService rankHistory;

    public MeController(PlayerDataService playerDataService, PlayerSummaryMapper mapper,
            PlayerProfileService profiles, RankHistoryService rankHistory) {
        this.playerDataService = playerDataService;
        this.mapper = mapper;
        this.profiles = profiles;
        this.rankHistory = rankHistory;
    }

    @GetMapping
    public MeResponse me(@AuthenticationPrincipal SteamPrincipal principal) {
        SteamId steamId = principal.steamId();
        var position = profiles.position(steamId.accountId()).orElse(null);
        try {
            PlayerSummary summary = playerDataService.getSummary(steamId.accountId());
            recordRank(steamId.accountId(), summary);
            return new MeResponse(Long.toString(steamId.steamId64()), steamId.accountId(),
                    mapper.toResponse(summary), position);
        } catch (PlayerNotFoundException e) {
            return new MeResponse(Long.toString(steamId.steamId64()), steamId.accountId(), null, position);
        }
    }

    /** Grava a medalha para o histórico; uma falha aqui não pode derrubar o /me. */
    private void recordRank(long accountId, PlayerSummary summary) {
        try {
            rankHistory.record(accountId, summary.rankTier(), summary.leaderboardRank());
        } catch (RuntimeException e) {
            log.warn("Não foi possível gravar a medalha da conta {}: {}", accountId, e.getMessage());
        }
    }

    /** Guarda a posição principal que o jogador escolheu. O app nunca deduz a posição do jogador. */
    @PutMapping("/posicao")
    public ResponseEntity<Void> changePosition(@AuthenticationPrincipal SteamPrincipal principal,
            @Valid @RequestBody PositionRequest request) {
        profiles.changePosition(principal.steamId().accountId(), request.position());
        return ResponseEntity.noContent().build();
    }
}
