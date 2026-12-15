package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.GameConstantsResponse;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.HeroItemsService;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.HeroItemBuild;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Heróis e itens do jogo e os itens mais comprados por herói, lidos da OpenDota e guardados em cache por um dia. */
@RestController
@Validated
@RequestMapping("/api/v1/constantes")
public class GameConstantsController {

    private final GameConstantsService constants;
    private final HeroItemsService heroItems;
    private final MetaService meta;

    public GameConstantsController(GameConstantsService constants, HeroItemsService heroItems, MetaService meta) {
        this.constants = constants;
        this.heroItems = heroItems;
        this.meta = meta;
    }

    @GetMapping
    public GameConstantsResponse constants() {
        return new GameConstantsResponse(constants.heroes(), constants.items());
    }

    /** Itens mais comprados no herói nas partidas públicas, por fase do jogo. */
    @GetMapping("/herois/{heroId}/itens")
    public HeroItemBuild heroItems(@PathVariable @Positive int heroId) {
        return heroItems.popular(heroId);
    }

    /** Meta do patch atual: escolhas e vitórias de cada herói por faixa de medalha e nos jogos profissionais. */
    @GetMapping("/meta")
    public CurrentMeta meta() {
        return meta.current();
    }
}
