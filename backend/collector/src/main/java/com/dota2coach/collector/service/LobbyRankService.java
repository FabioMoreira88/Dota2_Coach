package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.core.model.MatchLobbyRank;
import com.github.benmanes.caffeine.cache.Cache;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Medalha média de cada partida ranqueada do jogador, para estimar a medalha dele antes de o app existir. A lista
 * muda pouco ao longo do dia, então fica em cache por algumas horas.
 */
public class LobbyRankService {

    private final OpenDotaClient openDotaClient;
    private final Cache<Long, List<MatchLobbyRank>> cache;

    public LobbyRankService(OpenDotaClient openDotaClient, Cache<Long, List<MatchLobbyRank>> cache) {
        this.openDotaClient = openDotaClient;
        this.cache = cache;
    }

    /** Partidas com medalha média conhecida, da mais antiga para a mais recente. */
    public List<MatchLobbyRank> rankedMatches(long accountId) {
        return cache.get(accountId, id -> openDotaClient.getRankedLobbyRanks(id).stream()
                .filter(m -> m.averageRank() != null && m.averageRank() >= 10 && m.startTime() > 0)
                .map(m -> new MatchLobbyRank(Instant.ofEpochSecond(m.startTime()), m.averageRank()))
                .sorted(Comparator.comparing(MatchLobbyRank::startedAt))
                .toList());
    }
}
