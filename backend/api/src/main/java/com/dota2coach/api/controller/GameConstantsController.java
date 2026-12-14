package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.GameConstantsResponse;
import com.dota2coach.collector.service.GameConstantsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Heróis e itens do jogo, lidos da OpenDota e guardados em cache por um dia. */
@RestController
@RequestMapping("/api/v1/constantes")
public class GameConstantsController {

    private final GameConstantsService constants;

    public GameConstantsController(GameConstantsService constants) {
        this.constants = constants;
    }

    @GetMapping
    public GameConstantsResponse constants() {
        return new GameConstantsResponse(constants.heroes(), constants.items());
    }
}
