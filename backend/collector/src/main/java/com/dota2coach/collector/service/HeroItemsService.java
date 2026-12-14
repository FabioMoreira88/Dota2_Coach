package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaItemPopularityResponse;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroItemBuild.ItemCount;
import com.dota2coach.core.model.HeroItemBuild.Phase;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Itens mais comprados em cada herói, por fase, para comparar com a build do jogador. Fica em cache por um dia. */
public class HeroItemsService {

    /** Quantos itens cada fase mostra. */
    public static final int PER_PHASE = 6;

    private final OpenDotaClient openDotaClient;
    private final Cache<Integer, HeroItemBuild> cache;

    public HeroItemsService(OpenDotaClient openDotaClient, Cache<Integer, HeroItemBuild> cache) {
        this.openDotaClient = openDotaClient;
        this.cache = cache;
    }

    public HeroItemBuild popular(int heroId) {
        return cache.get(heroId, id -> {
            OpenDotaItemPopularityResponse p = openDotaClient.getItemPopularity(id);
            if (p == null) {
                return new HeroItemBuild(id, List.of());
            }
            return new HeroItemBuild(id, List.of(
                    phase("START", p.startGameItems()),
                    phase("EARLY", p.earlyGameItems()),
                    phase("MID", p.midGameItems()),
                    phase("LATE", p.lateGameItems())));
        });
    }

    private static Phase phase(String name, Map<Integer, Integer> counts) {
        List<ItemCount> items = counts == null ? List.of() : counts.entrySet().stream()
                .map(e -> new ItemCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(ItemCount::purchases).reversed()
                        .thenComparingInt(ItemCount::itemId))
                .limit(PER_PHASE)
                .toList();
        return new Phase(name, items);
    }
}
