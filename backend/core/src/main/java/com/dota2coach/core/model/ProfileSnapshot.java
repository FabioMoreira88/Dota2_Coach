package com.dota2coach.core.model;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Tudo o que o Raio-X precisa sobre um jogador, coletado de uma vez.
 *
 * @param matches partidas do jogador, da mais recente para a mais antiga
 * @param heroes heróis do jogo por id
 * @param items itens do jogo por id
 * @param heroMeta escolhas e vitórias públicas por herói
 * @param itemPopularity itens populares dos heróis que o jogador mais joga
 * @param matchDetails detalhes das partidas recentes com replay analisado, pelo id da partida
 * @param benchmarks percentis de desempenho dos heróis que o jogador mais joga
 * @param recentVersus partidas recentes contra e com cada herói, pelo id do herói; vazio se a OpenDota falhou
 */
public record ProfileSnapshot(
        PlayerSummary player,
        List<MatchRecord> matches,
        Map<Integer, Hero> heroes,
        Map<Integer, Item> items,
        Map<Integer, HeroMeta> heroMeta,
        Map<Integer, HeroItemPopularity> itemPopularity,
        Map<Integer, HeroBenchmark> benchmarks,
        Map<Long, MatchDetail> matchDetails,
        Instant collectedAt,
        Map<Integer, HeroVersus> recentVersus) {

    public ProfileSnapshot(
            PlayerSummary player,
            List<MatchRecord> matches,
            Map<Integer, Hero> heroes,
            Map<Integer, Item> items,
            Map<Integer, HeroMeta> heroMeta,
            Map<Integer, HeroItemPopularity> itemPopularity,
            Map<Integer, HeroBenchmark> benchmarks,
            Map<Long, MatchDetail> matchDetails,
            Instant collectedAt) {
        this(player, matches, heroes, items, heroMeta, itemPopularity, benchmarks, matchDetails, collectedAt,
                Map.of());
    }

    public ProfileSnapshot {
        matches = List.copyOf(matches);
        heroes = Map.copyOf(heroes);
        items = Map.copyOf(items);
        heroMeta = Map.copyOf(heroMeta);
        itemPopularity = Map.copyOf(itemPopularity);
        benchmarks = Map.copyOf(benchmarks);
        matchDetails = Map.copyOf(matchDetails);
        recentVersus = recentVersus == null ? Map.of() : Map.copyOf(recentVersus);
    }

    public String heroName(int heroId) {
        Hero hero = heroes.get(heroId);
        return hero == null ? "Herói " + heroId : hero.name();
    }

    public String itemName(int itemId) {
        Item item = items.get(itemId);
        return item == null ? "Item " + itemId : item.name();
    }
}
