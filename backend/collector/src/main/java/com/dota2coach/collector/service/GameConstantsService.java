package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.core.model.GameConstant;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.Comparator;
import java.util.List;

/** Heróis e itens do jogo com a chave das imagens, para a tela. Mudam só com patch, então ficam em cache. */
public class GameConstantsService {

    private static final String HERO_PREFIX = "npc_dota_hero_";
    private static final String HEROES = "heroes";
    private static final String ITEMS = "items";

    private final OpenDotaClient openDotaClient;
    private final Cache<String, List<GameConstant>> cache;

    public GameConstantsService(OpenDotaClient openDotaClient, Cache<String, List<GameConstant>> cache) {
        this.openDotaClient = openDotaClient;
        this.cache = cache;
    }

    /** Heróis por id, com a chave sem o prefixo "npc_dota_hero_". */
    public List<GameConstant> heroes() {
        return cache.get(HEROES, k -> openDotaClient.getHeroConstants().values().stream()
                .filter(h -> h.name() != null && h.localizedName() != null)
                .map(h -> new GameConstant(h.id(), h.name().startsWith(HERO_PREFIX)
                        ? h.name().substring(HERO_PREFIX.length()) : h.name(), h.localizedName()))
                .sorted(Comparator.comparingInt(GameConstant::id))
                .toList());
    }

    /** Itens por id, com a chave interna (ex.: "blink"). Itens sem nome de exibição ficam de fora. */
    public List<GameConstant> items() {
        return cache.get(ITEMS, k -> openDotaClient.getItemConstants().entrySet().stream()
                .filter(e -> e.getValue().displayName() != null)
                .map(e -> new GameConstant(e.getValue().id(), e.getKey(), e.getValue().displayName()))
                .sorted(Comparator.comparingInt(GameConstant::id))
                .toList());
    }
}
