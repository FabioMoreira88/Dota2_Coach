package com.dota2coach.api.controller;

import com.dota2coach.collector.gsi.GsiRecorder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recebe as mensagens que o Dota manda pelo Game State Integration e as grava para a análise depois do jogo. Só
 * existe com o gravador ligado, e o servidor do perfil gsi só escuta em 127.0.0.1. Não devolve nada além do
 * status: nada é mostrado durante a partida.
 */
@RestController
@ConditionalOnProperty(prefix = "dota2coach.gsi", name = "enabled", havingValue = "true")
public class GsiController {

    private final GsiRecorder recorder;

    public GsiController(GsiRecorder recorder) {
        this.recorder = recorder;
    }

    @PostMapping(path = "/gsi", consumes = MediaType.ALL_VALUE)
    public ResponseEntity<Void> receive(@RequestBody String body) {
        return switch (recorder.receive(body)) {
            case UNAUTHORIZED -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            case RECORDED, IGNORED -> ResponseEntity.ok().build();
        };
    }
}
