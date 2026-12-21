package com.dota2coach.collector.client.stratz;

import com.dota2coach.collector.support.RequestRateLimiter;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente mínimo da API GraphQL da <a href="https://stratz.com/api">STRATZ</a>, usado para o que a OpenDota não
 * tem: estatísticas de herói separadas por posição (1 a 5). Precisa de um token gratuito.
 */
public class StratzClient {

    private static final String SERVICE = "STRATZ";
    public static final int POSITIONS = 5;

    /** Partidas do herói em cada posição, numa chamada só (um apelido por posição). */
    static final String POSITIONS_QUERY;

    static {
        StringBuilder q = new StringBuilder("query ($hero: Short!) { heroStats {");
        for (int p = 1; p <= POSITIONS; p++) {
            q.append(" p").append(p).append(": stats(heroIds: [$hero], positionIds: [POSITION_").append(p)
                    .append("]) { matchCount }");
        }
        POSITIONS_QUERY = q.append(" } }").toString();
    }

    /** Itens iniciais e itens comprados por minuto do herói numa posição. */
    static final String ITEMS_QUERY = """
            query ($hero: Short!, $positions: [MatchPlayerPositionType]) {
              heroStats {
                stats(heroIds: [$hero], positionIds: $positions) { matchCount }
                itemStartingPurchase(heroId: $hero, positionIds: $positions) { itemId wasGiven matchCount }
                itemFullPurchase(heroId: $hero, positionIds: $positions) { itemId time matchCount }
              }
            }""";

    /** Partidas do herói com cada outro herói no mesmo time. */
    static final String ALLIES_QUERY = """
            query ($hero: Short!) {
              heroStats {
                matchUp(heroId: $hero, take: 200) { heroId with { heroId2 matchCount winCount } }
              }
            }""";

    /** Partidas e vitórias de quem terminou cada item no herói. */
    static final String ITEM_WINS_QUERY = """
            query ($hero: Short!) {
              heroStats {
                itemFullPurchase(heroId: $hero) { itemId matchCount winCount }
              }
            }""";

    /** Partidas e vitórias de um par (outro herói ou item). */
    public record Tally(int id, int matches, int wins) {}

    /** Uma linha de compra: o item, o minuto (null nos itens iniciais) e em quantas partidas. */
    public record Purchase(int itemId, Integer minute, int matches) {}

    /** Partidas do herói na posição, itens iniciais e compras ao longo da partida. */
    public record PositionItems(int matches, List<Purchase> starting, List<Purchase> purchases) {}

    private final RestClient restClient;
    private final RequestRateLimiter rateLimiter;

    public StratzClient(RestClient restClient, RequestRateLimiter rateLimiter) {
        this.restClient = restClient;
        this.rateLimiter = rateLimiter;
    }

    /** Partidas recentes do herói em cada posição, de 1 a 5. */
    public Map<Integer, Integer> positionMatches(int heroId) {
        JsonNode stats = query(POSITIONS_QUERY, Map.of("hero", heroId)).path("heroStats");
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (int p = 1; p <= POSITIONS; p++) {
            result.put(p, sumMatches(stats.path("p" + p)));
        }
        return result;
    }

    public PositionItems positionItems(int heroId, int position) {
        JsonNode stats = query(ITEMS_QUERY, Map.of("hero", heroId, "positions", List.of("POSITION_" + position)))
                .path("heroStats");
        List<Purchase> starting = new ArrayList<>();
        for (JsonNode row : stats.path("itemStartingPurchase")) {
            if (!row.path("wasGiven").asBoolean(false)) {
                starting.add(new Purchase(row.path("itemId").asInt(), null, row.path("matchCount").asInt()));
            }
        }
        List<Purchase> purchases = new ArrayList<>();
        for (JsonNode row : stats.path("itemFullPurchase")) {
            purchases.add(new Purchase(row.path("itemId").asInt(),
                    row.path("time").isNumber() ? row.path("time").asInt() : null, row.path("matchCount").asInt()));
        }
        return new PositionItems(sumMatches(stats.path("stats")), starting, purchases);
    }

    /** Partidas do herói com cada aliado (outro herói no mesmo time), pelo id do aliado. */
    public List<Tally> allies(int heroId) {
        JsonNode matchUp = query(ALLIES_QUERY, Map.of("hero", heroId)).path("heroStats").path("matchUp");
        JsonNode row = matchUp.isArray() ? matchUp.path(0) : matchUp;
        Map<Integer, int[]> byHero = new LinkedHashMap<>();
        for (JsonNode pair : row.path("with")) {
            int[] sum = byHero.computeIfAbsent(pair.path("heroId2").asInt(), k -> new int[2]);
            sum[0] += pair.path("matchCount").asInt();
            sum[1] += pair.path("winCount").asInt();
        }
        return tallies(byHero);
    }

    /** Partidas e vitórias de quem terminou cada item no herói, somando todos os minutos. */
    public List<Tally> itemWins(int heroId) {
        JsonNode rows = query(ITEM_WINS_QUERY, Map.of("hero", heroId)).path("heroStats").path("itemFullPurchase");
        Map<Integer, int[]> byItem = new LinkedHashMap<>();
        for (JsonNode row : rows) {
            int[] sum = byItem.computeIfAbsent(row.path("itemId").asInt(), k -> new int[2]);
            sum[0] += row.path("matchCount").asInt();
            sum[1] += row.path("winCount").asInt();
        }
        return tallies(byItem);
    }

    private static List<Tally> tallies(Map<Integer, int[]> sums) {
        List<Tally> out = new ArrayList<>();
        sums.forEach((id, s) -> {
            if (id > 0) {
                out.add(new Tally(id, s[0], s[1]));
            }
        });
        return out;
    }

    private static int sumMatches(JsonNode rows) {
        int total = 0;
        for (JsonNode row : rows) {
            total += row.path("matchCount").asInt();
        }
        return total;
    }

    private JsonNode query(String query, Map<String, Object> variables) {
        try {
            rateLimiter.acquire();
            JsonNode body = restClient.post()
                    .body(Map.of("query", query, "variables", variables))
                    .retrieve()
                    .body(JsonNode.class);
            if (body == null) {
                throw new ExternalServiceUnavailableException(SERVICE, null);
            }
            JsonNode errors = body.path("errors");
            if (errors.isArray() && !errors.isEmpty()) {
                throw new ExternalServiceUnavailableException(SERVICE,
                        new IllegalStateException(errors.get(0).path("message").asText("erro na consulta")));
            }
            return body.path("data");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExternalServiceUnavailableException(SERVICE, e);
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException(SERVICE, e);
        }
    }
}
