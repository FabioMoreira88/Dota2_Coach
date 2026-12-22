package com.dota2coach.api.controller;

import com.dota2coach.collector.service.GameGuideService;
import com.dota2coach.collector.service.HeroHistoryService;
import com.dota2coach.collector.service.HeroMatchupService;
import com.dota2coach.collector.service.ProBuildsService;
import com.dota2coach.core.exception.ResourceNotFoundException;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.dota2coach.core.model.game.HeroHistory;
import com.dota2coach.core.model.game.HeroMatchupsView;
import com.dota2coach.core.model.game.ItemCard;
import com.dota2coach.core.model.game.ItemDetail;
import com.dota2coach.core.model.game.ProBuilds;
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
    private final HeroMatchupService matchups;
    private final HeroHistoryService history;
    private final ProBuildsService proBuilds;

    public GameGuideController(GameGuideService guide, HeroMatchupService matchups, HeroHistoryService history,
            ProBuildsService proBuilds) {
        this.guide = guide;
        this.matchups = matchups;
        this.history = history;
        this.proBuilds = proBuilds;
    }

    @GetMapping("/herois")
    public List<HeroCard> heroes() {
        return guide.heroes();
    }

    @GetMapping("/herois/{heroId}")
    public HeroDetail hero(@PathVariable @Positive int heroId) {
        return guide.hero(heroId).orElseThrow(() -> new ResourceNotFoundException("Herói não encontrado"));
    }

    /** Adversários contra quem o herói vai bem e mal, aliados e os itens que mais e menos ganham nele. */
    @GetMapping("/herois/{heroId}/confrontos")
    public HeroMatchupsView heroMatchups(@PathVariable @Positive int heroId) {
        return matchups.matchups(heroId);
    }

    /** Quantas mudanças o herói teve em cada patch, por habilidade, talentos, inata e facetas. */
    @GetMapping("/herois/{heroId}/historia")
    public HeroHistory heroHistory(@PathVariable @Positive int heroId) {
        return history.history(heroId).orElseThrow(() -> new ResourceNotFoundException("Herói não encontrado"));
    }

    /** Ordem de skills e builds dos profissionais nas partidas recentes com o herói. */
    @GetMapping("/herois/{heroId}/profissionais")
    public ProBuilds heroProBuilds(@PathVariable @Positive int heroId) {
        return proBuilds.builds(heroId);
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
