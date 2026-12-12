package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.PositionRequest;
import com.dota2coach.api.dto.response.MeResponse;
import com.dota2coach.api.mapper.PlayerSummaryMapper;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.core.exception.PlayerNotFoundException;
import com.dota2coach.core.model.SteamId;
import com.dota2coach.core.service.PlayerProfileService;
import jakarta.validation.Valid;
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

    private final PlayerDataService playerDataService;
    private final PlayerSummaryMapper mapper;
    private final PlayerProfileService profiles;

    public MeController(PlayerDataService playerDataService, PlayerSummaryMapper mapper,
            PlayerProfileService profiles) {
        this.playerDataService = playerDataService;
        this.mapper = mapper;
        this.profiles = profiles;
    }

    @GetMapping
    public MeResponse me(@AuthenticationPrincipal SteamPrincipal principal) {
        SteamId steamId = principal.steamId();
        var position = profiles.position(steamId.accountId()).orElse(null);
        try {
            return new MeResponse(Long.toString(steamId.steamId64()), steamId.accountId(),
                    mapper.toResponse(playerDataService.getSummary(steamId.accountId())), position);
        } catch (PlayerNotFoundException e) {
            return new MeResponse(Long.toString(steamId.steamId64()), steamId.accountId(), null, position);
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
