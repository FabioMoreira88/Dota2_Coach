package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroProMatch;
import com.dota2coach.collector.dto.opendota.OpenDotaMatchBuild;
import com.dota2coach.collector.dto.opendota.OpenDotaMatchDetailResponse.Purchase;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.ProBuilds;
import com.dota2coach.core.model.game.ProBuilds.ItemTiming;
import com.dota2coach.core.model.game.ProBuilds.LevelPick;
import com.dota2coach.core.model.game.ProBuilds.ProGame;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Build e ordem de skills dos profissionais com um herói, pelas partidas profissionais recentes da OpenDota. Lê só as
 * {@link #MATCHES} mais recentes (uma chamada por partida) e guarda o resultado por algumas horas.
 */
public class ProBuildsService {

    private static final Logger log = LoggerFactory.getLogger(ProBuildsService.class);

    /** Quantas partidas profissionais recentes entram. */
    static final int MATCHES = 10;
    /** Até que nível a ordem de skills vai. */
    static final int MAX_LEVEL = 18;
    /** Compras que não contam como build: consumíveis, vigias e o que vira parte de outro item logo no começo. */
    static final Set<String> NOT_BUILD = Set.of("tango", "flask", "clarity", "enchanted_mango", "faerie_fire",
            "ward_observer", "ward_sentry", "ward_dispenser", "tpscroll", "smoke_of_deceit", "dust", "branches",
            "blood_grenade", "tome_of_knowledge", "cheese", "aegis", "refresher_shard", "aghanims_shard_roshan");

    private final OpenDotaClient openDota;
    private final Cache<Integer, ProBuilds> cache;
    private final Cache<String, Map<String, String>> abilityIds;

    public ProBuildsService(OpenDotaClient openDota, Cache<Integer, ProBuilds> cache,
            Cache<String, Map<String, String>> abilityIds) {
        this.openDota = openDota;
        this.cache = cache;
        this.abilityIds = abilityIds;
    }

    public ProBuilds builds(int heroId) {
        return cache.get(heroId, this::load);
    }

    private ProBuilds load(int heroId) {
        Map<String, String> ids = abilityIds.get("all", k -> openDota.getAbilityIds());
        List<ProGame> games = new ArrayList<>();
        for (OpenDotaHeroProMatch m : openDota.getHeroProMatches(heroId).stream().limit(MATCHES).toList()) {
            try {
                OpenDotaMatchBuild match = openDota.getMatchBuild(m.matchId());
                if (match == null || match.players() == null) {
                    continue;
                }
                match.players().stream()
                        .filter(p -> p.heroId() != null && p.heroId() == heroId)
                        .findFirst()
                        .ifPresent(p -> games.add(game(m, match, p, ids)));
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Partida {} indisponível para a build dos profissionais: {}", m.matchId(), e.getMessage());
            }
        }
        return new ProBuilds(heroId, skillOrder(games), games);
    }

    private static ProGame game(OpenDotaHeroProMatch m, OpenDotaMatchBuild match, OpenDotaMatchBuild.Player p,
            Map<String, String> ids) {
        boolean radiant = Boolean.TRUE.equals(p.radiant());
        boolean won = match.radiantWin() != null && match.radiantWin() == radiant;
        String player = p.proName() != null && !p.proName().isBlank() ? p.proName() : p.personaName();
        List<String> skills = p.abilityUpgrades() == null ? List.of()
                : p.abilityUpgrades().stream().map(id -> ids.get(String.valueOf(id))).filter(Objects::nonNull)
                        .toList();
        return new ProGame(m.matchId(), match.startTime(), player, m.leagueName(), won, zero(p.kills()),
                zero(p.deaths()), zero(p.assists()), match.duration() == null ? 0 : match.duration() / 60,
                items(p.purchaseLog()), skills);
    }

    static List<ItemTiming> items(List<Purchase> log) {
        if (log == null) {
            return List.of();
        }
        List<ItemTiming> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Purchase purchase : log) {
            String key = purchase.key();
            if (key == null || key.startsWith("recipe_") || NOT_BUILD.contains(key) || !seen.add(key)) {
                continue;
            }
            int time = purchase.time() == null ? 0 : purchase.time();
            out.add(new ItemTiming(key, Math.max(0, Math.floorDiv(time, 60))));
        }
        return out;
    }

    static List<LevelPick> skillOrder(List<ProGame> games) {
        List<LevelPick> order = new ArrayList<>();
        for (int level = 1; level <= MAX_LEVEL; level++) {
            Map<String, int[]> tally = new HashMap<>();
            int total = 0;
            for (ProGame g : games) {
                if (g.skills().size() >= level) {
                    int[] t = tally.computeIfAbsent(g.skills().get(level - 1), k -> new int[2]);
                    t[0]++;
                    t[1] += g.won() ? 1 : 0;
                    total++;
                }
            }
            if (total == 0) {
                break;
            }
            // A mais escolhida; no empate, a de chave menor, para a resposta não mudar de uma vez para outra.
            String bestKey = null;
            for (Map.Entry<String, int[]> e : tally.entrySet()) {
                int[] cur = e.getValue();
                if (bestKey == null || cur[0] > tally.get(bestKey)[0]
                        || (cur[0] == tally.get(bestKey)[0] && e.getKey().compareTo(bestKey) < 0)) {
                    bestKey = e.getKey();
                }
            }
            Map.Entry<String, int[]> best = Map.entry(bestKey, tally.get(bestKey));
            int[] t = best.getValue();
            order.add(new LevelPick(level, best.getKey(), best.getKey().startsWith("special_bonus"),
                    t[0] / (double) total, t[1] / (double) t[0]));
        }
        return order;
    }

    private static int zero(Integer v) {
        return v == null ? 0 : v;
    }
}
