package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.CheckoutRequest;
import com.dota2coach.api.dto.response.AssinaturaResponse;
import com.dota2coach.api.dto.response.RedirectResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AssinaturaService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tela "Minha assinatura": situação, página de pagamento e portal da Stripe. */
@RestController
@RequestMapping("/api/v1/me/assinatura")
public class AssinaturaController {

    private final AssinaturaService assinaturas;

    public AssinaturaController(AssinaturaService assinaturas) {
        this.assinaturas = assinaturas;
    }

    @GetMapping
    public AssinaturaResponse situacao(@AuthenticationPrincipal SteamPrincipal principal) {
        return AssinaturaResponse.of(assinaturas.situacao(principal.steamId().accountId()));
    }

    /** Abre a página de pagamento da Stripe; o navegador vai para o endereço devolvido. */
    @PostMapping("/checkout")
    public RedirectResponse checkout(@AuthenticationPrincipal SteamPrincipal principal,
            @Valid @RequestBody CheckoutRequest request) {
        return new RedirectResponse(assinaturas.checkout(principal.steamId().accountId(), request.oferta(),
                request.origem()));
    }

    /** Abre o portal da Stripe para trocar o cartão, ver as faturas ou cancelar a renovação. */
    @PostMapping("/portal")
    public RedirectResponse portal(@AuthenticationPrincipal SteamPrincipal principal) {
        return new RedirectResponse(assinaturas.portal(principal.steamId().accountId()));
    }

    /** Direito de arrependimento: nos 7 primeiros dias, cancela na hora e devolve o pagamento. */
    @PostMapping("/reembolso")
    public AssinaturaResponse reembolso(@AuthenticationPrincipal SteamPrincipal principal) {
        long accountId = principal.steamId().accountId();
        assinaturas.reembolsar(accountId);
        return AssinaturaResponse.of(assinaturas.situacao(accountId));
    }
}
