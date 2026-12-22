package com.dota2coach.collector.service;

import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.AbilityInteraction;
import com.dota2coach.core.model.game.HeroAbility;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tabela de todas as skills de herói com o que atravessa BKB e o que se dissipa, montada a partir das páginas de
 * herói do {@link GameGuideService} (que já ficam em cache).
 */
public class AbilityInteractionService {

    private static final Logger log = LoggerFactory.getLogger(AbilityInteractionService.class);
    private static final String ALL = "all";

    private final GameGuideService guide;
    private final Cache<String, List<AbilityInteraction>> cache;

    public AbilityInteractionService(GameGuideService guide, Cache<String, List<AbilityInteraction>> cache) {
        this.guide = guide;
        this.cache = cache;
    }

    /** Skills com informação de BKB ou de dissipação, na ordem dos heróis e depois das skills. */
    public List<AbilityInteraction> all() {
        return cache.get(ALL, k -> load());
    }

    private List<AbilityInteraction> load() {
        List<AbilityInteraction> out = new ArrayList<>();
        for (HeroCard card : guide.heroes()) {
            Optional<HeroDetail> detail;
            try {
                detail = guide.hero(card.id());
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Herói {} fora da tabela de BKB e dissipação: {}", card.id(), e.getMessage());
                continue;
            }
            if (detail.isEmpty() || detail.get().abilities() == null) {
                continue;
            }
            for (HeroAbility a : detail.get().abilities()) {
                if (a.piercesImmunity() != null || a.dispellable() != null) {
                    out.add(new AbilityInteraction(card.id(), card.key(), card.name(), a.key(), a.name(),
                            a.ultimate(), a.damageType(), a.piercesImmunity(), a.dispellable()));
                }
            }
        }
        return List.copyOf(out);
    }
}
