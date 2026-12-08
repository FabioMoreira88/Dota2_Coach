package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaPlayerHeroResponse;
import com.dota2coach.collector.mapper.OpenDotaMatchMapper;
import com.dota2coach.collector.mapper.OpenDotaReferenceMapper;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.HeroBenchmark;
import com.dota2coach.core.model.HeroItemPopularity;
import com.dota2coach.core.model.HeroMatchups;
import com.dota2coach.core.model.HeroMeta;
import com.dota2coach.core.model.HeroVersus;
import com.dota2coach.core.model.MatchDetail;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.PatchMeta;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.ProfileSnapshot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Coleta na OpenDota tudo o que o Raio-X precisa e pede a análise dos replays recentes. */
public class ProfileSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(ProfileSnapshotService.class);

    /** Quantas partidas recentes definem os heróis "atuais" do jogador. */
    static final int RECENT_MATCHES = 100;
    /** Para quantos desses heróis buscar popularidade de itens e percentis (duas chamadas por herói). */
    static final int ITEM_POPULARITY_HEROES = 10;
    /** Quantas partidas recentes com replay analisado detalhar (uma chamada grande por partida). */
    static final int DETAILED_MATCHES = 20;
    /** A Valve mantém os replays por cerca de duas semanas; depois disso a OpenDota não consegue analisar. */
    static final Duration REPLAY_AVAILABILITY = Duration.ofDays(14);
    /** Para quantos inimigos que mais vencem o jogador buscar os confrontos (uma chamada por herói). */
    static final int TOUGHEST_ENEMIES = 3;
    /** Partidas contra um herói para considerá-lo um inimigo difícil. */
    static final int MIN_GAMES_AGAINST = 5;
    /** Rotas da OpenDota em /scenarios/laneRoles. */
    static final Map<Lane, Integer> LANE_ROLES =
            new EnumMap<>(Map.of(Lane.SAFE_LANE, 1, Lane.MID_LANE, 2, Lane.OFF_LANE, 3));

    private final OpenDotaClient openDotaClient;
    private final PlayerDataService playerDataService;
    private final Clock clock;

    public ProfileSnapshotService(OpenDotaClient openDotaClient, PlayerDataService playerDataService, Clock clock) {
        this.openDotaClient = openDotaClient;
        this.playerDataService = playerDataService;
        this.clock = clock;
    }

    /**
     * Coleta perfil, partidas, heróis, itens, meta por faixa e itens populares dos heróis mais jogados
     * recentemente, mais os detalhes de até {@link #DETAILED_MATCHES} partidas recentes analisadas. Faz cerca de
     * 52 chamadas à OpenDota.
     */
    public ProfileSnapshot collect(long accountId) {
        PlayerSummary player = playerDataService.getSummary(accountId);
        List<MatchRecord> matches = OpenDotaMatchMapper.toMatchRecords(openDotaClient.getMatches(accountId));
        var heroes = OpenDotaReferenceMapper.toHeroes(openDotaClient.getHeroConstants().values());
        var items = OpenDotaReferenceMapper.toItems(openDotaClient.getItemConstants());
        var heroMeta = OpenDotaReferenceMapper.toHeroMeta(openDotaClient.getHeroStats());
        List<Integer> topHeroes = recentTopHeroes(matches);
        Map<Integer, HeroItemPopularity> itemPopularity = topHeroes.stream()
                .map(heroId -> OpenDotaReferenceMapper.toItemPopularity(
                        heroId, openDotaClient.getItemPopularity(heroId)))
                .collect(Collectors.toMap(HeroItemPopularity::heroId, Function.identity()));
        Map<Integer, HeroBenchmark> benchmarks = topHeroes.stream()
                .map(heroId -> OpenDotaReferenceMapper.toHeroBenchmark(heroId, openDotaClient.getBenchmarks(heroId)))
                .collect(Collectors.toMap(HeroBenchmark::heroId, Function.identity()));
        Map<Long, MatchDetail> details = matchDetails(matches);
        Map<Integer, HeroVersus> versus = recentVersus(accountId);
        return new ProfileSnapshot(player, matches, heroes, items, heroMeta, itemPopularity, benchmarks,
                details, Instant.now(clock), versus, patchMeta(versus));
    }

    /**
     * Patch atual, meta das três rotas e confrontos dos inimigos que mais vencem o jogador (até 7 chamadas).
     * Cada parte que falha fica vazia, sem interromper o Raio-X.
     */
    PatchMeta patchMeta(Map<Integer, HeroVersus> versus) {
        String patch = null;
        Instant patchSince = null;
        try {
            var current = OpenDotaReferenceMapper.currentPatch(openDotaClient.getPatches());
            if (current.isPresent()) {
                patch = current.get().name();
                patchSince = OpenDotaReferenceMapper.patchDate(current.get());
            }
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Não foi possível buscar o patch atual: {}", e.getMessage());
        }
        Map<Lane, Map<Integer, HeroMeta.PickWin>> byLane = new EnumMap<>(Lane.class);
        LANE_ROLES.forEach((lane, role) -> {
            try {
                byLane.put(lane, OpenDotaReferenceMapper.toLaneMeta(openDotaClient.getLaneRoles(role)));
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Não foi possível buscar o meta da rota {}: {}", lane, e.getMessage());
            }
        });
        Map<Integer, HeroMatchups> enemyMatchups = new LinkedHashMap<>();
        for (int enemy : toughestEnemies(versus)) {
            try {
                enemyMatchups.put(enemy,
                        OpenDotaReferenceMapper.toHeroMatchups(enemy, openDotaClient.getHeroMatchups(enemy)));
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Não foi possível buscar os confrontos do herói {}: {}", enemy, e.getMessage());
            }
        }
        return new PatchMeta(patch, patchSince, byLane, enemyMatchups);
    }

    /** Heróis inimigos contra quem o jogador mais perde, com amostra mínima, do pior para o melhor. */
    static List<Integer> toughestEnemies(Map<Integer, HeroVersus> versus) {
        return versus.values().stream()
                .filter(v -> v.againstGames() >= MIN_GAMES_AGAINST)
                .sorted(Comparator.comparingDouble((HeroVersus v) -> v.againstWins() / (double) v.againstGames())
                        .thenComparing(Comparator.comparingInt(HeroVersus::againstGames).reversed())
                        .thenComparingInt(HeroVersus::heroId))
                .limit(TOUGHEST_ENEMIES)
                .map(HeroVersus::heroId)
                .toList();
    }

    /** Contra e com quais heróis o jogador jogou nas partidas recentes. Se a OpenDota falhar, segue sem. */
    Map<Integer, HeroVersus> recentVersus(long accountId) {
        try {
            return openDotaClient.getRecentHeroes(accountId, RECENT_MATCHES).stream()
                    .filter(h -> h.againstGames() > 0 || h.withGames() > 0)
                    .collect(Collectors.toMap(OpenDotaPlayerHeroResponse::heroId,
                            h -> new HeroVersus(h.heroId(), h.againstGames(), h.againstWin(), h.withGames(),
                                    h.withWin()), (a, b) -> a));
        } catch (ExternalServiceUnavailableException e) {
            log.warn("Não foi possível buscar o histórico contra cada herói: {}", e.getMessage());
            return Map.of();
        }
    }

    /**
     * Pede a análise das partidas recentes que ainda não foram analisadas e cujo replay ainda existe.
     * Uma falha em uma partida não interrompe as demais.
     *
     * @param matches partidas do jogador, da mais recente para a mais antiga
     * @param limit máximo de pedidos
     * @return ids das partidas cuja análise foi pedida
     */
    public List<Long> requestReplayParsing(List<MatchRecord> matches, int limit) {
        Instant oldestWithReplay = Instant.now(clock).minus(REPLAY_AVAILABILITY);
        List<Long> requested = new ArrayList<>();
        for (MatchRecord match : matches) {
            if (requested.size() >= limit || match.startTime().isBefore(oldestWithReplay)) {
                break;
            }
            if (match.parsed()) {
                continue;
            }
            try {
                openDotaClient.requestParse(match.matchId());
                requested.add(match.matchId());
            } catch (ExternalServiceUnavailableException e) {
                log.warn("Não foi possível pedir a análise da partida {}: {}", match.matchId(), e.getMessage());
            }
        }
        return requested;
    }

    /** Detalhes das partidas recentes com replay analisado. Uma partida que falha fica de fora. */
    Map<Long, MatchDetail> matchDetails(List<MatchRecord> matches) {
        Map<Long, MatchDetail> details = new LinkedHashMap<>();
        matches.stream()
                .limit(RECENT_MATCHES)
                .filter(MatchRecord::parsed)
                .limit(DETAILED_MATCHES)
                .forEach(match -> {
                    try {
                        OpenDotaMatchMapper.toMatchDetail(openDotaClient.getMatch(match.matchId()), match.heroId())
                                .ifPresent(detail -> details.put(match.matchId(), detail));
                    } catch (ExternalServiceUnavailableException e) {
                        log.warn("Não foi possível detalhar a partida {}: {}", match.matchId(), e.getMessage());
                    }
                });
        return details;
    }

    /** Heróis mais jogados nas partidas recentes, do mais jogado para o menos. */
    static List<Integer> recentTopHeroes(List<MatchRecord> matches) {
        Map<Integer, Long> games = matches.stream()
                .limit(RECENT_MATCHES)
                .collect(Collectors.groupingBy(MatchRecord::heroId, LinkedHashMap::new, Collectors.counting()));
        return games.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .limit(ITEM_POPULARITY_HEROES)
                .map(Map.Entry::getKey)
                .toList();
    }
}
