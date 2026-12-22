package com.dota2coach.api.controller;

import com.dota2coach.collector.service.AbilityInteractionService;
import com.dota2coach.core.model.game.AbilityInteraction;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Aba Jogo: o que atravessa BKB e o que se dissipa, em todas as skills de herói. */
@RestController
@RequestMapping("/api/v1/jogo")
public class AbilityInteractionController {

    private final AbilityInteractionService interactions;

    public AbilityInteractionController(AbilityInteractionService interactions) {
        this.interactions = interactions;
    }

    @GetMapping("/skills")
    public List<AbilityInteraction> skills() {
        return interactions.all();
    }
}
