package com.dota2coach.api.controller;

import com.dota2coach.api.dto.request.PairRequest;
import com.dota2coach.api.dto.response.RecorderDeviceResponse;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import com.dota2coach.api.security.SteamPrincipal;
import com.dota2coach.api.service.GsiRecordingsService;
import com.dota2coach.api.service.PlanoService;
import com.dota2coach.api.service.RecorderService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Página "Gravação da partida": situação, pareamento do app de gravação e o arquivo para o modo desenvolvedor. */
@RestController
@RequestMapping("/api/v1/gravacao")
public class RecordingController {

    static final String CONFIG_FILE_NAME = "gamestate_integration_dota2coach.cfg";

    private final GsiRecordingsService recordings;
    private final RecorderService recorder;
    private final PlanoService planos;

    public RecordingController(GsiRecordingsService recordings, RecorderService recorder, PlanoService planos) {
        this.recordings = recordings;
        this.recorder = recorder;
        this.planos = planos;
    }

    @GetMapping
    public RecordingStatusResponse status(@AuthenticationPrincipal SteamPrincipal principal) {
        return recordings.status(principal.steamId().accountId());
    }

    /** O jogador digita o código que o app de gravação mostra; a gravação faz parte do Pro. */
    @PostMapping("/parear")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pair(@AuthenticationPrincipal SteamPrincipal principal, @Valid @RequestBody PairRequest request) {
        planos.exigirGravacao(principal.steamId().accountId());
        recorder.confirm(principal.steamId().accountId(), request.code());
    }

    /** Aparelhos com o app de gravação conectados à conta. */
    @GetMapping("/aparelhos")
    public List<RecorderDeviceResponse> devices(@AuthenticationPrincipal SteamPrincipal principal) {
        return recorder.devices(principal.steamId().accountId()).stream().map(RecorderDeviceResponse::of).toList();
    }

    /** Desconecta um aparelho: o app dele para de enviar. */
    @DeleteMapping("/aparelhos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal SteamPrincipal principal, @PathVariable long id) {
        recorder.revoke(principal.steamId().accountId(), id);
    }

    /** Baixa o arquivo para a pasta gamestate_integration do Dota. O token vai só no arquivo, nunca na tela. */
    @GetMapping("/configuracao")
    public ResponseEntity<String> configFile() {
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(CONFIG_FILE_NAME).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(recordings.configFile());
    }
}
