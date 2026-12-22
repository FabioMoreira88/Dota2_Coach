package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.ConcederPlanoRequest;
import com.dota2coach.api.dto.response.AdminResumoResponse;
import com.dota2coach.api.dto.response.AssinaturaResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Página /admin. Cada pedido confere se a conta está na lista {@code dota2coach.lancamento.admins}. */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping("/resumo")
    public AdminResumoResponse resumo(@AuthenticationPrincipal SteamPrincipal principal) {
        admin.exigirAdmin(principal.steamId().accountId());
        return AdminResumoResponse.of(admin.resumo());
    }

    @GetMapping("/contas/{accountId}/assinatura")
    public AssinaturaResponse assinatura(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable long accountId) {
        admin.exigirAdmin(principal.steamId().accountId());
        return AssinaturaResponse.of(admin.situacao(accountId));
    }

    /** Dá Pro ou Fundador à mão por alguns dias (testes, parceiros, compensação). */
    @PutMapping("/contas/{accountId}/assinatura")
    public AssinaturaResponse conceder(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable long accountId, @Valid @RequestBody ConcederPlanoRequest request) {
        long eu = principal.steamId().accountId();
        admin.exigirAdmin(eu);
        return AssinaturaResponse.of(admin.conceder(eu, accountId, request.plano(), request.dias()));
    }

    @DeleteMapping("/contas/{accountId}/assinatura")
    public AssinaturaResponse revogar(@AuthenticationPrincipal SteamPrincipal principal,
            @PathVariable long accountId) {
        long eu = principal.steamId().accountId();
        admin.exigirAdmin(eu);
        return AssinaturaResponse.of(admin.revogar(eu, accountId));
    }
}
