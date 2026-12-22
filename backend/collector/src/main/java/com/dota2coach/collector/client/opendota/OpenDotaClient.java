package com.dota2coach.collector.client.opendota;

import com.dota2coach.collector.config.OpenDotaProperties;
import com.dota2coach.collector.dto.opendota.OpenDotaAbilityConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaBenchmarksResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroDurationResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroMatchupResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroProMatch;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroRankingResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroStatsResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaItemConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaItemPopularityResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaItemTimingResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaLaneRoleResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaLobbyRankResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaPatchConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaMatchBuild;
import com.dota2coach.collector.dto.opendota.OpenDotaMatchDetailResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaMatchResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaParseRequestResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaPlayerHeroResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaPlayerResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaRatingResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaWinLossResponse;
import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.collector.support.Sleeper;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriBuilder;

/**
 * Cliente HTTP da <a href="https://docs.opendota.com/">OpenDota API</a>.
 *
 * <p>Respeita o limite de chamadas por minuto e tenta de novo, com espera crescente, em caso de
 * 429, erro 5xx ou falha de rede. Não guarda cache: isso fica no service.
 */
public class OpenDotaClient {

    private static final Logger log = LoggerFactory.getLogger(OpenDotaClient.class);
    private static final String SERVICE = "OpenDota";
    /** lobby_type das partidas ranqueadas. */
    private static final int RANKED_LOBBY = 7;

    private final RestClient restClient;
    private final OpenDotaProperties properties;
    private final RequestRateLimiter rateLimiter;
    private final Sleeper sleeper;

    public OpenDotaClient(
            RestClient restClient,
            OpenDotaProperties properties,
            RequestRateLimiter rateLimiter,
            Sleeper sleeper) {
        this.restClient = restClient;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.sleeper = sleeper;
    }

    /** Perfil do jogador, ou nulo quando a OpenDota não conhece a conta (404). */
    public OpenDotaPlayerResponse getPlayer(long accountId) {
        try {
            return get(uri -> uri.path("/players/{id}").build(accountId),
                    new ParameterizedTypeReference<OpenDotaPlayerResponse>() {});
        } catch (ExternalServiceUnavailableException e) {
            if (e.getCause() instanceof HttpClientErrorException.NotFound) {
                return null;
            }
            throw e;
        }
    }

    public OpenDotaWinLossResponse getWinLoss(long accountId) {
        return get(uri -> uri.path("/players/{id}/wl").build(accountId),
                new ParameterizedTypeReference<OpenDotaWinLossResponse>() {});
    }

    /**
     * Heróis das últimas {@code limit} partidas significativas: jogados, contra e com o jogador.
     */
    public List<OpenDotaPlayerHeroResponse> getRecentHeroes(long accountId, int limit) {
        List<OpenDotaPlayerHeroResponse> heroes = get(
                uri -> uri.path("/players/{id}/heroes").queryParam("limit", limit).build(accountId),
                new ParameterizedTypeReference<List<OpenDotaPlayerHeroResponse>>() {});
        return heroes == null ? List.of() : heroes;
    }

    /** MMR antigo do jogador, quando a conta o expunha; vazio para a maioria das contas atuais. */
    public List<OpenDotaRatingResponse> getRatings(long accountId) {
        List<OpenDotaRatingResponse> ratings = get(uri -> uri.path("/players/{id}/ratings").build(accountId),
                new ParameterizedTypeReference<List<OpenDotaRatingResponse>>() {});
        return ratings == null ? List.of() : ratings;
    }

    /** Partidas ranqueadas do jogador (lobby 7) só com a data e a medalha média, da mais recente para a mais antiga. */
    public List<OpenDotaLobbyRankResponse> getRankedLobbyRanks(long accountId) {
        List<OpenDotaLobbyRankResponse> matches = get(
                uri -> uri.path("/players/{id}/matches")
                        .queryParam("lobby_type", RANKED_LOBBY)
                        .queryParam("project", "start_time", "average_rank")
                        .build(accountId),
                new ParameterizedTypeReference<List<OpenDotaLobbyRankResponse>>() {});
        return matches == null ? List.of() : matches;
    }

    /** Ranking do jogador em cada herói, comparado aos outros jogadores do mesmo herói. */
    public List<OpenDotaHeroRankingResponse> getHeroRankings(long accountId) {
        List<OpenDotaHeroRankingResponse> rankings = get(
                uri -> uri.path("/players/{id}/rankings").build(accountId),
                new ParameterizedTypeReference<List<OpenDotaHeroRankingResponse>>() {});
        return rankings == null ? List.of() : rankings;
    }

    public List<OpenDotaPlayerHeroResponse> getHeroes(long accountId) {
        List<OpenDotaPlayerHeroResponse> heroes = get(
                uri -> uri.path("/players/{id}/heroes").build(accountId),
                new ParameterizedTypeReference<List<OpenDotaPlayerHeroResponse>>() {});
        return heroes == null ? List.of() : heroes;
    }

    /**
     * Todas as partidas do jogador, da mais recente para a mais antiga. Por padrão a OpenDota devolve só
     * partidas "significativas" (exclui Turbo e modos de evento).
     */
    public List<OpenDotaMatchResponse> getMatches(long accountId) {
        List<OpenDotaMatchResponse> matches = get(
                uri -> uri.path("/players/{id}/matches")
                        .queryParam("project", OpenDotaMatchResponse.PROJECTED_FIELDS.toArray())
                        .build(accountId),
                new ParameterizedTypeReference<List<OpenDotaMatchResponse>>() {});
        return matches == null ? List.of() : matches;
    }

    /**
     * Até {@code limit} partidas do jogador, da mais recente para a mais antiga, pulando as {@code offset} mais
     * recentes.
     */
    public List<OpenDotaMatchResponse> getRecentMatches(long accountId, int limit, int offset) {
        List<OpenDotaMatchResponse> matches = get(
                uri -> uri.path("/players/{id}/matches")
                        .queryParam("limit", limit)
                        .queryParam("offset", offset)
                        .queryParam("project", OpenDotaMatchResponse.PROJECTED_FIELDS.toArray())
                        .build(accountId),
                new ParameterizedTypeReference<List<OpenDotaMatchResponse>>() {});
        return matches == null ? List.of() : matches;
    }

    /** Até {@code limit} partidas mais recentes do jogador com um herói. */
    public List<OpenDotaMatchResponse> getRecentMatchesOnHero(long accountId, int heroId, int limit) {
        List<OpenDotaMatchResponse> matches = get(
                uri -> uri.path("/players/{id}/matches")
                        .queryParam("hero_id", heroId)
                        .queryParam("limit", limit)
                        .queryParam("project", OpenDotaMatchResponse.PROJECTED_FIELDS.toArray())
                        .build(accountId),
                new ParameterizedTypeReference<List<OpenDotaMatchResponse>>() {});
        return matches == null ? List.of() : matches;
    }

    /** Partidas profissionais recentes com o herói, da mais recente para a mais antiga. */
    public List<OpenDotaHeroProMatch> getHeroProMatches(int heroId) {
        List<OpenDotaHeroProMatch> matches = get(uri -> uri.path("/heroes/{id}/matches").build(heroId),
                new ParameterizedTypeReference<List<OpenDotaHeroProMatch>>() {});
        return matches == null ? List.of() : matches;
    }

    /** Uma partida lida só com a ordem das skills e as compras de cada jogador. */
    public OpenDotaMatchBuild getMatchBuild(long matchId) {
        return get(uri -> uri.path("/matches/{id}").build(matchId),
                new ParameterizedTypeReference<OpenDotaMatchBuild>() {});
    }

    /** Nome interno de cada habilidade (e talento) pelo id em texto. */
    public Map<String, String> getAbilityIds() {
        Map<String, String> ids = get(uri -> uri.path("/constants/ability_ids").build(),
                new ParameterizedTypeReference<Map<String, String>>() {});
        return ids == null ? Map.of() : ids;
    }

    /** Heróis do jogo, indexados pelo id em texto. */
    public Map<String, OpenDotaHeroConstant> getHeroConstants() {
        Map<String, OpenDotaHeroConstant> heroes = get(uri -> uri.path("/constants/heroes").build(),
                new ParameterizedTypeReference<Map<String, OpenDotaHeroConstant>>() {});
        return heroes == null ? Map.of() : heroes;
    }

    /** Itens do jogo, indexados pelo nome interno. */
    public Map<String, OpenDotaItemConstant> getItemConstants() {
        Map<String, OpenDotaItemConstant> items = get(uri -> uri.path("/constants/items").build(),
                new ParameterizedTypeReference<Map<String, OpenDotaItemConstant>>() {});
        return items == null ? Map.of() : items;
    }

    /** Habilidades do jogo, indexadas pelo nome interno, com o tipo de dano. */
    public Map<String, OpenDotaAbilityConstant> getAbilityConstants() {
        Map<String, OpenDotaAbilityConstant> abilities = get(uri -> uri.path("/constants/abilities").build(),
                new ParameterizedTypeReference<Map<String, OpenDotaAbilityConstant>>() {});
        return abilities == null ? Map.of() : abilities;
    }

    /** Partidas públicas recentes do herói por faixa de duração, com vitórias. */
    public List<OpenDotaHeroDurationResponse> getHeroDurations(int heroId) {
        List<OpenDotaHeroDurationResponse> durations = get(uri -> uri.path("/heroes/{id}/durations").build(heroId),
                new ParameterizedTypeReference<List<OpenDotaHeroDurationResponse>>() {});
        return durations == null ? List.of() : durations;
    }

    /** Partidas públicas recentes do herói contra cada outro herói, com vitórias. */
    public List<OpenDotaItemTimingResponse> getItemTimings(int heroId) {
        List<OpenDotaItemTimingResponse> timings =
                get(uri -> uri.path("/scenarios/itemTimings").queryParam("hero_id", heroId).build(),
                        new ParameterizedTypeReference<List<OpenDotaItemTimingResponse>>() {});
        return timings == null ? List.of() : timings;
    }

    public List<OpenDotaHeroMatchupResponse> getHeroMatchups(int heroId) {
        List<OpenDotaHeroMatchupResponse> matchups = get(uri -> uri.path("/heroes/{id}/matchups").build(heroId),
                new ParameterizedTypeReference<List<OpenDotaHeroMatchupResponse>>() {});
        return matchups == null ? List.of() : matchups;
    }

    /** Patches do jogo, do mais antigo para o mais novo. */
    public List<OpenDotaPatchConstant> getPatches() {
        List<OpenDotaPatchConstant> patches = get(uri -> uri.path("/constants/patch").build(),
                new ParameterizedTypeReference<List<OpenDotaPatchConstant>>() {});
        return patches == null ? List.of() : patches;
    }

    /**
     * Notas de todos os patches desde o 7.06d, por patch (ex.: "7_42a"). Em cada um, {@code heroes} traz por herói
     * uma lista de notas gerais ou um mapa da habilidade (ou "talents", "hero_facet"...) para as notas.
     */
    public Map<String, JsonNode> getPatchNotes() {
        Map<String, JsonNode> notes = get(uri -> uri.path("/constants/patchnotes").build(),
                new ParameterizedTypeReference<Map<String, JsonNode>>() {});
        return notes == null ? Map.of() : notes;
    }

    /** Partidas e vitórias de cada herói na rota (1 segura, 2 meio, 3 difícil), por faixa de duração. */
    public List<OpenDotaLaneRoleResponse> getLaneRoles(int laneRole) {
        List<OpenDotaLaneRoleResponse> roles =
                get(uri -> uri.path("/scenarios/laneRoles").queryParam("lane_role", laneRole).build(),
                        new ParameterizedTypeReference<List<OpenDotaLaneRoleResponse>>() {});
        return roles == null ? List.of() : roles;
    }

    /** Escolhas e vitórias de cada herói em partidas públicas recentes, por faixa de medalha. */
    public List<OpenDotaHeroStatsResponse> getHeroStats() {
        List<OpenDotaHeroStatsResponse> stats = get(uri -> uri.path("/heroStats").build(),
                new ParameterizedTypeReference<List<OpenDotaHeroStatsResponse>>() {});
        return stats == null ? List.of() : stats;
    }

    public OpenDotaItemPopularityResponse getItemPopularity(int heroId) {
        return get(uri -> uri.path("/heroes/{id}/itemPopularity").build(heroId),
                new ParameterizedTypeReference<OpenDotaItemPopularityResponse>() {});
    }

    /** Detalhes de uma partida. Com replay analisado a resposta é grande (alguns MB). */
    public OpenDotaMatchDetailResponse getMatch(long matchId) {
        return get(uri -> uri.path("/matches/{id}").build(matchId),
                new ParameterizedTypeReference<OpenDotaMatchDetailResponse>() {});
    }

    /** Percentis de ouro, XP, last hits, dano e mortes por minuto do herói em partidas públicas recentes. */
    public OpenDotaBenchmarksResponse getBenchmarks(int heroId) {
        return get(uri -> uri.path("/benchmarks").queryParam("hero_id", heroId).build(),
                new ParameterizedTypeReference<OpenDotaBenchmarksResponse>() {});
    }

    /**
     * Pede à OpenDota que baixe e analise o replay da partida. A análise é assíncrona: os dados aparecem
     * na partida minutos depois. Replays só ficam disponíveis por algumas semanas.
     */
    public OpenDotaParseRequestResponse requestParse(long matchId) {
        return call(HttpMethod.POST, uri -> uri.path("/request/{id}").build(matchId),
                new ParameterizedTypeReference<OpenDotaParseRequestResponse>() {});
    }

    private <T> T get(Function<UriBuilder, URI> uri, ParameterizedTypeReference<T> type) {
        return call(HttpMethod.GET, uri, type);
    }

    private <T> T call(HttpMethod method, Function<UriBuilder, URI> uri, ParameterizedTypeReference<T> type) {
        Duration backoff = properties.initialBackoff();
        for (int attempt = 1; ; attempt++) {
            try {
                rateLimiter.acquire();
                return restClient.method(method)
                        .uri(builder -> uri.apply(withApiKey(builder)))
                        .retrieve()
                        .body(type);
            } catch (HttpClientErrorException.TooManyRequests
                    | HttpServerErrorException
                    | ResourceAccessException e) {
                if (attempt >= properties.maxAttempts()) {
                    throw new ExternalServiceUnavailableException(SERVICE, e);
                }
                log.warn("OpenDota falhou (tentativa {} de {}): {}",
                        attempt, properties.maxAttempts(), e.getMessage());
                pause(backoff);
                backoff = backoff.multipliedBy(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ExternalServiceUnavailableException(SERVICE, e);
            } catch (RestClientException e) {
                throw new ExternalServiceUnavailableException(SERVICE, e);
            }
        }
    }

    private UriBuilder withApiKey(UriBuilder builder) {
        return properties.hasApiKey() ? builder.queryParam("api_key", properties.apiKey()) : builder;
    }

    private void pause(Duration duration) {
        try {
            sleeper.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceUnavailableException(SERVICE, e);
        }
    }
}
