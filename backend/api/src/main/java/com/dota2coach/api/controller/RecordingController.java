package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.RecordingStatusResponse;
import com.dota2coach.api.service.GsiRecordingsService;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Página "Gravação da partida": situação do gravador do GSI e o arquivo de configuração para o Dota. */
@RestController
@RequestMapping("/api/v1/gravacao")
public class RecordingController {

    static final String CONFIG_FILE_NAME = "gamestate_integration_dota2coach.cfg";

    private final GsiRecordingsService recordings;

    public RecordingController(GsiRecordingsService recordings) {
        this.recordings = recordings;
    }

    @GetMapping
    public RecordingStatusResponse status() {
        return recordings.status();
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
