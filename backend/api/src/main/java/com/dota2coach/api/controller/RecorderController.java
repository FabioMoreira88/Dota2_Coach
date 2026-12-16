package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.RecorderSignalRequest;
import com.dota2coach.api.dto.request.StartPairingRequest;
import com.dota2coach.api.dto.response.PairingResultResponse;
import com.dota2coach.api.dto.response.PairingStartedResponse;
import com.dota2coach.api.dto.response.RecorderMeResponse;
import com.dota2coach.api.service.RecorderService;
import com.dota2coach.core.model.RecorderDevice;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Chamadas do app de gravação (sem sessão nem cookie). Depois do pareamento, o app se identifica com
 * {@code Authorization: Bearer <token>}. Nada daqui é mostrado durante a partida: o app só grava e envia depois.
 */
@RestController
@Validated
@RequestMapping("/api/v1/gravador")
public class RecorderController {

    private static final String BEARER = "Bearer ";

    private final RecorderService recorder;

    public RecorderController(RecorderService recorder) {
        this.recorder = recorder;
    }

    /** O app pede um código para o jogador digitar no site. */
    @PostMapping("/pareamento")
    @ResponseStatus(HttpStatus.CREATED)
    public PairingStartedResponse startPairing(@Valid @RequestBody StartPairingRequest request) {
        RecorderService.PairingStarted started = recorder.startPairing(request.deviceName());
        return new PairingStartedResponse(started.pairingId(), started.code(), started.expiresAt());
    }

    /** O app pergunta, a cada poucos segundos, se o jogador já confirmou o código. */
    @GetMapping("/pareamento/{pairingId}")
    public PairingResultResponse pairing(@PathVariable String pairingId) {
        RecorderService.PairingResult result = recorder.poll(pairingId);
        return new PairingResultResponse(result.status().name(), result.token(), result.accountId());
    }

    /** O app confere se o token ainda vale. */
    @GetMapping("/eu")
    public RecorderMeResponse me(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth) {
        RecorderDevice device = recorder.authenticate(token(auth));
        return new RecorderMeResponse(device.getAccountId(), device.getName());
    }

    /** O app desconecta a própria conta: o token deixa de valer. */
    @DeleteMapping("/eu")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth) {
        recorder.revokeSelf(token(auth));
    }

    /** Sinal de vida do app, a cada 30 segundos. */
    @PostMapping("/sinal")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void signal(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
            @RequestBody RecorderSignalRequest request) {
        recorder.signal(token(auth), request.dotaConnected(), request.recordingMatchId(), request.closing());
    }

    /** Gravação de uma partida que terminou ({@code <match_id>.jsonl.gz}, como o gravador grava). */
    @PutMapping(path = "/partidas/{matchId}", consumes = "application/gzip")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upload(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
            @PathVariable @Min(1) @Max(Long.MAX_VALUE) long matchId, HttpServletRequest request) throws IOException {
        recorder.upload(token(auth), matchId, request.getInputStream());
    }

    private static String token(String header) {
        return header != null && header.startsWith(BEARER) ? header.substring(BEARER.length()) : null;
    }
}
