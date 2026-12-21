package com.dota2coach.api.controller;

import com.dota2coach.collector.service.GameGuideService;
import com.dota2coach.core.exception.ResourceNotFoundException;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.dota2coach.core.model.game.ItemCard;
import com.dota2coach.core.model.game.ItemDetail;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aba Jogo: todos os heróis e itens, com skills, talentos, atributos e receitas, em português. */
@RestController
@Validated
@RequestMapping("/api/v1/jogo")
public class GameGuideController {

    private final GameGuideService guide;

    public GameGuideController(GameGuideService guide) {
        this.guide = guide;
    }

    @GetMapping("/herois")
    public List<HeroCard> heroes() {
        return guide.heroes();
    }

    @GetMapping("/herois/{heroId}")
    public HeroDetail hero(@PathVariable @Positive int heroId) {
        return guide.hero(heroId).orElseThrow(() -> new ResourceNotFoundException("Herói não encontrado"));
    }

    @GetMapping("/itens")
    public List<ItemCard> items() {
        return guide.items();
    }

    @GetMapping("/itens/{itemId}")
    public ItemDetail item(@PathVariable @Positive int itemId) {
        return guide.item(itemId).orElseThrow(() -> new ResourceNotFoundException("Item não encontrado"));
    }
}
