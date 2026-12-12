package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroConstant;
import com.dota2coach.collector.mapper.OpenDotaMatchMapper;
import com.dota2coach.core.model.MatchRecord;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Partidas recentes do jogador para a lista do app, com o nome dos heróis. Fica em cache por pouco tempo, para uma
 * partida nova aparecer logo; os nomes dos heróis ficam em cache por mais tempo.
 */
public class RecentMatchService {

    /** Quantas partidas a lista mostra. */
    public static final int LIMIT = 20;

    private static final String HEROES = "heroes";

    private final OpenDotaClient openDotaClient;
    private final Cache<Long, List<MatchRecord>> recent;
    private final Cache<String, Map<Integer, String>> heroNames;

    public RecentMatchService(OpenDotaClient openDotaClient, Cache<Long, List<MatchRecord>> recent,
            Cache<String, Map<Integer, String>> heroNames) {
        this.openDotaClient = openDotaClient;
        this.recent = recent;
        this.heroNames = heroNames;
    }

    /** Até {@link #LIMIT} partidas, da mais recente para a mais antiga. */
    public List<MatchRecord> recent(long accountId) {
        return recent.get(accountId, id -> OpenDotaMatchMapper.toMatchRecords(
                openDotaClient.getRecentMatches(id, LIMIT)));
    }

    /** Nome de cada herói pelo id. */
    public Map<Integer, String> heroNames() {
        return heroNames.get(HEROES, key -> openDotaClient.getHeroConstants().values().stream()
                .filter(h -> h.localizedName() != null)
                .collect(Collectors.toMap(OpenDotaHeroConstant::id, OpenDotaHeroConstant::localizedName,
                        (a, b) -> a)));
    }
}
