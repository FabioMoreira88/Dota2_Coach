package com.dota2coach.api.controller;

import com.dota2coach.api.service.HeroMoversService;
import com.dota2coach.core.model.HeroMovers;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Meta: os heróis cuja vitória mais mudou desde o patch anterior e nos últimos dias. */
@RestController
@RequestMapping("/api/v1/constantes/meta")
public class HeroMoversController {

    private final HeroMoversService movers;

    public HeroMoversController(HeroMoversService movers) {
        this.movers = movers;
    }

    @GetMapping("/tendencias")
    public HeroMovers movers() {
        return movers.movers();
    }
}
