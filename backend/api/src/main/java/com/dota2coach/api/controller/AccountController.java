package com.dota2coach.api.controller;

import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AccountDeletionService;
import com.dota2coach.api.service.AssinaturaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A conta do jogador no app. */
@RestController
@RequestMapping("/api/v1/me")
public class AccountController {

    private final AccountDeletionService deletion;
    private final AssinaturaService assinaturas;

    public AccountController(AccountDeletionService deletion, AssinaturaService assinaturas) {
        this.deletion = deletion;
        this.assinaturas = assinaturas;
    }

    /** Para a cobrança na Stripe, apaga todos os dados da conta e encerra a sessão. */
    @DeleteMapping("/conta")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal SteamPrincipal principal, HttpServletRequest request) {
        assinaturas.cancelarAoExcluirConta(principal.steamId().accountId());
        deletion.delete(principal.steamId().accountId());
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}
