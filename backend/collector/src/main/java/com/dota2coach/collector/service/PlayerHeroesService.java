package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroRankingResponse;
import com.dota2coach.core.model.PlayerHero;
import com.github.benmanes.caffeine.cache.Cache;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Heróis que o jogador já jogou, com partidas, vitórias e o ranking da OpenDota em cada um. */
public class PlayerHeroesService {

    private final OpenDotaClient openDotaClient;
    private final Cache<Long, List<PlayerHero>> cache;

    public PlayerHeroesService(OpenDotaClient openDotaClient, Cache<Long, List<PlayerHero>> cache) {
        this.openDotaClient = openDotaClient;
        this.cache = cache;
    }

    /** Heróis com pelo menos uma partida, do mais jogado para o menos jogado. */
    public List<PlayerHero> heroes(long accountId) {
        return cache.get(accountId, id -> {
            Map<Integer, Double> ranks = openDotaClient.getHeroRankings(id).stream()
                    .filter(r -> r.percentRank() != null)
                    .collect(Collectors.toMap(OpenDotaHeroRankingResponse::heroId,
                            OpenDotaHeroRankingResponse::percentRank, (a, b) -> a));
            return openDotaClient.getHeroes(id).stream()
                    .filter(h -> h.games() > 0)
                    .map(h -> new PlayerHero(h.heroId(), h.games(), h.win(),
                            h.lastPlayed() > 0 ? Instant.ofEpochSecond(h.lastPlayed()) : null,
                            ranks.get(h.heroId())))
                    .sorted(Comparator.comparingInt(PlayerHero::games).reversed())
                    .toList();
        });
    }
}
