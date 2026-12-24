package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.MensagemRequest;
import com.dota2coach.api.dto.request.RespostaRequest;
import com.dota2coach.api.dto.request.StatusMensagemRequest;
import com.dota2coach.api.dto.response.CaixaResponse;
import com.dota2coach.api.dto.response.MensagemResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.AdminService;
import com.dota2coach.api.service.AtendimentoService;
import com.dota2coach.core.enums.StatusMensagem;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Fale conosco: o jogador manda e lê as respostas; a administração responde em /admin. */
@RestController
public class AtendimentoController {

    private final AtendimentoService atendimento;
    private final AdminService admin;

    public AtendimentoController(AtendimentoService atendimento, AdminService admin) {
        this.atendimento = atendimento;
        this.admin = admin;
    }

    @PostMapping("/api/v1/me/mensagens")
    @ResponseStatus(HttpStatus.CREATED)
    public MensagemResponse enviar(@AuthenticationPrincipal SteamPrincipal principal,
            @Valid @RequestBody MensagemRequest request,
            @RequestHeader(value = HttpHeaders.USER_AGENT, required = false) String navegador) {
        String contexto = "Página: " + (request.pagina() == null ? "?" : request.pagina())
                + (navegador == null ? "" : " | Navegador: " + navegador);
        return MensagemResponse.of(atendimento.enviar(principal.steamId().accountId(), request.tipo(),
                request.texto(), contexto));
    }

    @GetMapping("/api/v1/me/mensagens")
    public List<MensagemResponse> minhas(@AuthenticationPrincipal SteamPrincipal principal) {
        return atendimento.minhas(principal.steamId().accountId()).stream().map(MensagemResponse::of).toList();
    }

    @GetMapping("/api/v1/admin/mensagens")
    public List<MensagemResponse> caixaDeEntrada(@AuthenticationPrincipal SteamPrincipal principal,
            @RequestParam(required = false) StatusMensagem status) {
        admin.exigirAdmin(principal.steamId().accountId());
        return atendimento.caixaDeEntrada(status).stream().map(MensagemResponse::of).toList();
    }

    @GetMapping("/api/v1/admin/mensagens/resumo")
    public CaixaResponse caixa(@AuthenticationPrincipal SteamPrincipal principal) {
        admin.exigirAdmin(principal.steamId().accountId());
        AtendimentoService.Caixa c = atendimento.caixa();
        return new CaixaResponse(c.novas(), c.atrasadas());
    }

    @PostMapping("/api/v1/admin/mensagens/{id}/resposta")
    public MensagemResponse responder(@AuthenticationPrincipal SteamPrincipal principal, @PathVariable long id,
            @Valid @RequestBody RespostaRequest request) {
        long eu = principal.steamId().accountId();
        admin.exigirAdmin(eu);
        return MensagemResponse.of(atendimento.responder(eu, id, request.texto()));
    }

    @PutMapping("/api/v1/admin/mensagens/{id}/status")
    public MensagemResponse mudarStatus(@AuthenticationPrincipal SteamPrincipal principal, @PathVariable long id,
            @Valid @RequestBody StatusMensagemRequest request) {
        admin.exigirAdmin(principal.steamId().accountId());
        return MensagemResponse.of(atendimento.mudarStatus(id, request.status()));
    }
}
