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

    /** Quantas partidas cada página da lista mostra. */
    public static final int LIMIT = 20;

    /** Última página que a lista pode pedir (contando da 0), para não varrer o histórico inteiro. */
    public static final int MAX_PAGE = 24;

    private static final String HEROES = "heroes";

    private final OpenDotaClient openDotaClient;
    private final Cache<Page, List<MatchRecord>> recent;
    private final Cache<String, Map<Integer, String>> heroNames;

    public RecentMatchService(OpenDotaClient openDotaClient, Cache<Page, List<MatchRecord>> recent,
            Cache<String, Map<Integer, String>> heroNames) {
        this.openDotaClient = openDotaClient;
        this.recent = recent;
        this.heroNames = heroNames;
    }

    /** Chave do cache: a conta e a página. */
    public record Page(long accountId, int page) {}

    /** As {@link #LIMIT} partidas mais recentes, da mais recente para a mais antiga. */
    public List<MatchRecord> recent(long accountId) {
        return recent(accountId, 0);
    }

    /** Até {@link #LIMIT} partidas da página {@code page} (0 é a mais recente), da mais recente para a mais antiga. */
    public List<MatchRecord> recent(long accountId, int page) {
        if (page < 0 || page > MAX_PAGE) {
            throw new IllegalArgumentException("Página fora do intervalo: " + page);
        }
        return recent.get(new Page(accountId, page), key -> OpenDotaMatchMapper.toMatchRecords(
                openDotaClient.getRecentMatches(key.accountId(), LIMIT, key.page() * LIMIT)));
    }

    /** Nome de cada herói pelo id. */
    public Map<Integer, String> heroNames() {
        return heroNames.get(HEROES, key -> openDotaClient.getHeroConstants().values().stream()
                .filter(h -> h.localizedName() != null)
                .collect(Collectors.toMap(OpenDotaHeroConstant::id, OpenDotaHeroConstant::localizedName,
                        (a, b) -> a)));
    }
}
