package com.dota2coach.api.controller;

import com.dota2coach.api.dto.response.GameConstantsResponse;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.HeroItemsService;
import com.dota2coach.collector.service.HeroPositionItemsService;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroPositionShare;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Heróis e itens do jogo e os itens mais comprados por herói, lidos da OpenDota e guardados em cache por um dia. */
@RestController
@Validated
@RequestMapping("/api/v1/constantes")
public class GameConstantsController {

    private final GameConstantsService constants;
    private final HeroItemsService heroItems;
    private final MetaService meta;
    private final HeroPositionItemsService positionItems;

    public GameConstantsController(GameConstantsService constants, HeroItemsService heroItems, MetaService meta,
            HeroPositionItemsService positionItems) {
        this.constants = constants;
        this.heroItems = heroItems;
        this.meta = meta;
        this.positionItems = positionItems;
    }

    @GetMapping
    public GameConstantsResponse constants() {
        return new GameConstantsResponse(constants.heroes(), constants.items());
    }

    /**
     * Itens mais comprados no herói nas partidas públicas, por fase do jogo. Com {@code posicao} (1 a 5) e a
     * STRATZ configurada, só nas partidas em que o herói foi jogado naquela posição; sem STRATZ, a build geral.
     */
    @GetMapping("/herois/{heroId}/itens")
    public HeroItemBuild heroItems(@PathVariable @Positive int heroId,
            @RequestParam(name = "posicao", required = false) @Min(1) @Max(5) Integer position) {
        if (position != null && positionItems.enabled()) {
            return positionItems.popular(heroId, position);
        }
        return heroItems.popular(heroId);
    }

    /** Em quantas partidas recentes o herói foi jogado em cada posição; vazio quando a STRATZ não está configurada. */
    @GetMapping("/herois/{heroId}/posicoes")
    public List<HeroPositionShare> heroPositions(@PathVariable @Positive int heroId) {
        return positionItems.positions(heroId);
    }

    /** Meta do patch atual: escolhas e vitórias de cada herói por faixa de medalha e nos jogos profissionais. */
    @GetMapping("/meta")
    public CurrentMeta meta() {
        return meta.current();
    }
}
