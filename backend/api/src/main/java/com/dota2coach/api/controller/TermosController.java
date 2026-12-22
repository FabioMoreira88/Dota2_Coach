package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.AceiteTermosRequest;
import com.dota2coach.api.dto.response.TermosResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.TermosService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aceite dos termos de uso e confirmação dos 18 anos, pedidos antes de assinar. */
@RestController
@RequestMapping("/api/v1/me/termos")
public class TermosController {

    private final TermosService termos;

    public TermosController(TermosService termos) {
        this.termos = termos;
    }

    @GetMapping
    public TermosResponse situacao(@AuthenticationPrincipal SteamPrincipal principal) {
        return TermosResponse.of(TermosService.VERSAO, termos.aceite(principal.steamId().accountId()).orElse(null));
    }

    @PostMapping
    public TermosResponse aceitar(@AuthenticationPrincipal SteamPrincipal principal,
            @Valid @RequestBody AceiteTermosRequest request) {
        return TermosResponse.of(TermosService.VERSAO,
                termos.aceitar(principal.steamId().accountId(), request.versao(), request.maiorIdade()));
    }
}
