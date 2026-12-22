package com.dota2coach.collector.config;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.client.steam.SteamOpenIdClient;
import com.dota2coach.collector.client.stratz.StratzClient;
import com.dota2coach.collector.client.valve.ValveDatafeedClient;
import com.dota2coach.collector.service.GameConstantsService;
import com.dota2coach.collector.service.AbilityInteractionService;
import com.dota2coach.collector.service.GameGuideService;
import com.dota2coach.collector.service.HeroComparisonService;
import com.dota2coach.collector.service.HeroHistoryService;
import com.dota2coach.collector.service.HeroItemsService;
import com.dota2coach.collector.service.HeroMatchupService;
import com.dota2coach.collector.service.HeroPositionItemsService;
import com.dota2coach.collector.service.LobbyRankService;
import com.dota2coach.collector.service.MatchDataService;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.collector.service.PlayerHeroesService;
import com.dota2coach.collector.service.ProBuildsService;
import com.dota2coach.collector.service.ProfileSnapshotService;
import com.dota2coach.collector.service.RecentMatchService;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.collector.support.Sleeper;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.GameConstant;
import com.dota2coach.core.model.HeroBenchmark;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroPositionShare;
import com.dota2coach.core.model.MatchLobbyRank;
import com.dota2coach.core.model.MatchRecord;
import com.dota2coach.core.model.PlayerHero;
import com.dota2coach.core.model.PlayerSummary;
import com.dota2coach.core.model.game.HeroComparison;
import com.dota2coach.core.model.game.AbilityInteraction;
import com.dota2coach.core.model.game.HeroDetail;
import com.dota2coach.core.model.game.HeroHistory;
import com.dota2coach.core.model.game.HeroMatchupsView;
import com.dota2coach.core.model.game.ItemDetail;
import com.dota2coach.core.model.game.ProBuilds;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Beans do módulo de coleta. */
@Configuration
@EnableConfigurationProperties({OpenDotaProperties.class, SteamProperties.class, StratzProperties.class,
        ValveProperties.class})
public class CollectorConfig {

    private static final Duration STEAM_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public OpenDotaClient openDotaClient(RestClient.Builder builder, OpenDotaProperties properties) {
        RestClient restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory(properties.connectTimeout(), properties.readTimeout()))
                .build();
        return new OpenDotaClient(
                restClient,
                properties,
                new RequestRateLimiter(properties.requestsPerMinute()),
                Sleeper.SYSTEM);
    }

    @Bean
    public SteamOpenIdClient steamOpenIdClient(RestClient.Builder builder, SteamProperties properties) {
        RestClient restClient = builder
                .requestFactory(requestFactory(STEAM_TIMEOUT, STEAM_TIMEOUT))
                .build();
        return new SteamOpenIdClient(restClient, properties.openIdEndpoint());
    }

    /**
     * Cliente HTTP do JDK forçado em HTTP/1.1: a negociação HTTP/2 do JDK com alguns servidores e proxies
     * pode travar até o timeout, e essas APIs não ganham nada com HTTP/2.
     */
    private static ClientHttpRequestFactory requestFactory(Duration connectTimeout, Duration readTimeout) {
        return ClientHttpRequestFactoryBuilder.jdk()
                .withHttpClientCustomizer(client -> client.version(HttpClient.Version.HTTP_1_1))
                .build(ClientHttpRequestFactorySettings.defaults()
                        .withConnectTimeout(connectTimeout)
                        .withReadTimeout(readTimeout));
    }

    @Bean
    public PlayerDataService playerDataService(OpenDotaClient client, OpenDotaProperties properties) {
        return new PlayerDataService(client, Caffeine.newBuilder()
                .expireAfterWrite(properties.cacheTtl())
                .maximumSize(10_000)
                .<Long, PlayerSummary>build());
    }

    @Bean
    public RecentMatchService recentMatchService(OpenDotaClient client) {
        return new RecentMatchService(client,
                Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(2)).maximumSize(10_000)
                        .<RecentMatchService.Page, List<MatchRecord>>build(),
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24)).maximumSize(1)
                        .<String, Map<Integer, String>>build());
    }

    @Bean
    public GameConstantsService gameConstantsService(OpenDotaClient client) {
        return new GameConstantsService(client, Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24))
                .maximumSize(2).<String, List<GameConstant>>build());
    }

    /** Aba Jogo: textos em português do datafeed da Valve e a estrutura das constantes da OpenDota. */
    @Bean
    public GameGuideService gameGuideService(RestClient.Builder builder, OpenDotaClient client,
            ValveProperties properties) {
        RestClient restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory(properties.connectTimeout(), properties.readTimeout()))
                .build();
        Duration day = Duration.ofHours(24);
        return new GameGuideService(client, new ValveDatafeedClient(restClient, properties.language()),
                Caffeine.newBuilder().expireAfterWrite(day).maximumSize(2).<String, List<?>>build(),
                Caffeine.newBuilder().expireAfterWrite(day).maximumSize(300)
                        .<Integer, Optional<HeroDetail>>build(),
                Caffeine.newBuilder().expireAfterWrite(day).maximumSize(1_000)
                        .<Integer, Optional<ItemDetail>>build());
    }

    @Bean
    public PlayerHeroesService playerHeroesService(OpenDotaClient client) {
        return new PlayerHeroesService(client, Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10))
                .maximumSize(10_000).<Long, List<PlayerHero>>build());
    }

    @Bean
    public HeroItemsService heroItemsService(OpenDotaClient client) {
        return new HeroItemsService(client, Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24))
                .maximumSize(200).<Integer, HeroItemBuild>build());
    }

    /** Cliente da STRATZ, ou um vazio sem {@code STRATZ_TOKEN} no .env (aí o app não chama a STRATZ). */
    @Bean
    public StratzAccess stratzAccess(RestClient.Builder builder, StratzProperties properties) {
        if (!properties.hasToken()) {
            return new StratzAccess(null);
        }
        RestClient restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("Authorization", "Bearer " + properties.token())
                // A STRATZ pede que os clientes da API se identifiquem com este User-Agent.
                .defaultHeader("User-Agent", "STRATZ_API")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(requestFactory(properties.connectTimeout(), properties.readTimeout()))
                .build();
        return new StratzAccess(new StratzClient(restClient, new RequestRateLimiter(properties.requestsPerMinute())));
    }

    /** Itens por posição pela STRATZ; sem token, o serviço fica desligado. */
    @Bean
    public HeroPositionItemsService heroPositionItemsService(StratzAccess stratz, GameConstantsService constants) {
        return new HeroPositionItemsService(stratz.client(), constants,
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24)).maximumSize(200)
                        .<Integer, List<HeroPositionShare>>build(),
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24)).maximumSize(1_000)
                        .<String, HeroItemBuild>build());
    }

    /** Build e ordem de skills dos profissionais com cada herói, para a aba Jogo. */
    @Bean
    public ProBuildsService proBuildsService(OpenDotaClient client) {
        return new ProBuildsService(client,
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(6)).maximumSize(200)
                        .<Integer, ProBuilds>build(),
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24)).maximumSize(1)
                        .<String, Map<String, String>>build());
    }

    /** O jogador num herói comparado com os percentis públicos dele, para a aba Jogo. */
    @Bean
    public HeroComparisonService heroComparisonService(OpenDotaClient client) {
        return new HeroComparisonService(client,
                Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24)).maximumSize(200)
                        .<Integer, HeroBenchmark>build(),
                Caffeine.newBuilder().expireAfterWrite(Duration.ofMinutes(10)).maximumSize(10_000)
                        .<HeroComparisonService.Key, HeroComparison>build());
    }

    /** O que mudou em cada herói patch a patch, para a aba Jogo. */
    @Bean
    public HeroHistoryService heroHistoryService(OpenDotaClient client) {
        Duration day = Duration.ofHours(24);
        return new HeroHistoryService(client,
                Caffeine.newBuilder().expireAfterWrite(day).maximumSize(300).<Integer, Optional<HeroHistory>>build(),
                Caffeine.newBuilder().expireAfterWrite(day).maximumSize(1).<String, Map<String, JsonNode>>build());
    }

    /** O que atravessa BKB e o que se dissipa em todas as skills de herói, para a aba Jogo. */
    @Bean
    public AbilityInteractionService abilityInteractionService(GameGuideService guide) {
        return new AbilityInteractionService(guide, Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(24))
                .maximumSize(1).<String, List<AbilityInteraction>>build(),
                Executors.newSingleThreadExecutor(Thread.ofPlatform().name("tabela-skills").daemon().factory()));
    }

    /** Aliados, adversários e vitória por item de cada herói, para a aba Jogo. */
    @Bean
    public HeroMatchupService heroMatchupService(OpenDotaClient client, StratzAccess stratz) {
        return new HeroMatchupService(client, stratz.client(), Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(24)).maximumSize(300).<Integer, HeroMatchupsView>build());
    }

    @Bean
    public MetaService metaService(OpenDotaClient client) {
        return new MetaService(client, Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(6))
                .maximumSize(1).<String, CurrentMeta>build());
    }

    @Bean
    public LobbyRankService lobbyRankService(OpenDotaClient client) {
        return new LobbyRankService(client, Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(6))
                .maximumSize(10_000).<Long, List<MatchLobbyRank>>build());
    }

    @Bean
    public MatchDataService matchDataService(OpenDotaClient client) {
        return new MatchDataService(client);
    }

    @Bean
    public ProfileSnapshotService profileSnapshotService(
            OpenDotaClient client, PlayerDataService playerDataService, Clock clock) {
        return new ProfileSnapshotService(client, playerDataService, clock);
    }
}
