package com.dota2coach.collector.service;

import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.AbilityInteraction;
import com.dota2coach.core.model.game.AbilityInteractions;
import com.dota2coach.core.model.game.HeroAbility;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tabela de todas as skills de herói com o que atravessa BKB e o que se dissipa, montada a partir das páginas de
 * herói do {@link GameGuideService} (que já ficam em cache). A montagem lê todos os heróis e demora mais do que uma
 * requisição aguenta, então roda em segundo plano: quem pede antes de ficar pronta recebe o andamento.
 */
public class AbilityInteractionService {

    private static final Logger log = LoggerFactory.getLogger(AbilityInteractionService.class);
    private static final String ALL = "all";

    private final GameGuideService guide;
    private final Cache<String, List<AbilityInteraction>> cache;
    private final Executor executor;
    private final AtomicBoolean loading = new AtomicBoolean();
    private final AtomicInteger loaded = new AtomicInteger();
    private final AtomicInteger total = new AtomicInteger();

    public AbilityInteractionService(GameGuideService guide, Cache<String, List<AbilityInteraction>> cache,
            Executor executor) {
        this.guide = guide;
        this.cache = cache;
        this.executor = executor;
    }

    /** A tabela pronta, ou o andamento da montagem (que começa aqui se ainda não começou). */
    public AbilityInteractions all() {
        List<AbilityInteraction> ready = cache.getIfPresent(ALL);
        if (ready != null) {
            return new AbilityInteractions(true, ready.size(), ready.size(), ready);
        }
        if (loading.compareAndSet(false, true)) {
            loaded.set(0);
            total.set(0);
            executor.execute(() -> {
                try {
                    cache.put(ALL, load());
                } catch (RuntimeException e) {
                    log.warn("Não deu para montar a tabela de BKB e dissipação: {}", e.getMessage());
                } finally {
                    loading.set(false);
                }
            });
        }
        List<AbilityInteraction> now = cache.getIfPresent(ALL);
        if (now != null) {
            return new AbilityInteractions(true, now.size(), now.size(), now);
        }
        return new AbilityInteractions(false, loaded.get(), total.get(), List.of());
    }

    private List<AbilityInteraction> load() {
        List<HeroCard> heroes = guide.heroes();
        total.set(heroes.size());
        List<AbilityInteraction> out = new ArrayList<>();
        for (HeroCard card : heroes) {
            Optional<HeroDetail> detail;
            try {
                detail = guide.hero(card.id());
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Herói {} fora da tabela de BKB e dissipação: {}", card.id(), e.getMessage());
                continue;
            } finally {
                loaded.incrementAndGet();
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
