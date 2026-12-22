package com.dota2coach.api.controller;

import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AccountDeletionService;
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

    public AccountController(AccountDeletionService deletion) {
        this.deletion = deletion;
    }

    /** Apaga todos os dados da conta e encerra a sessão. */
    @DeleteMapping("/conta")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal SteamPrincipal principal, HttpServletRequest request) {
        deletion.delete(principal.steamId().accountId());
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }
}
