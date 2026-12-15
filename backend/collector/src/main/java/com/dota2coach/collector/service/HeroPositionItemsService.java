package com.dota2coach.collector.service;

import com.dota2coach.collector.client.stratz.StratzClient;
import com.dota2coach.collector.client.stratz.StratzClient.PositionItems;
import com.dota2coach.collector.client.stratz.StratzClient.Purchase;
import com.dota2coach.core.model.GameConstant;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroItemBuild.ItemCount;
import com.dota2coach.core.model.HeroItemBuild.Phase;
import com.dota2coach.core.model.HeroPositionShare;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;

/**
 * Itens mais comprados num herói em cada posição (1 a 5), pela STRATZ. Sem token configurado, fica desligado e a
 * tela usa só a build geral da OpenDota. Os resultados ficam em cache por um dia.
 */
public class HeroPositionItemsService {

    /** Até esse minuto a compra conta como começo de jogo; até {@link #MID_UNTIL}, meio. */
    static final int EARLY_UNTIL = 10;
    static final int MID_UNTIL = 25;

    /** Consumíveis que todo mundo compra várias vezes e esconderiam a build nas fases depois do início. */
    static final Set<String> CONSUMABLES = Set.of("tpscroll", "ward_observer", "ward_sentry", "ward_dispenser",
            "tango", "tango_single", "flask", "clarity", "enchanted_mango", "faerie_fire", "dust", "smoke_of_deceit",
            "blood_grenade", "tome_of_knowledge", "famango", "great_famango", "greater_famango");

    private final StratzClient stratz;
    private final GameConstantsService constants;
    private final Cache<Integer, List<HeroPositionShare>> positionsCache;
    private final Cache<String, HeroItemBuild> itemsCache;

    public HeroPositionItemsService(StratzClient stratz, GameConstantsService constants,
            Cache<Integer, List<HeroPositionShare>> positionsCache, Cache<String, HeroItemBuild> itemsCache) {
        this.stratz = stratz;
        this.constants = constants;
        this.positionsCache = positionsCache;
        this.itemsCache = itemsCache;
    }

    /** Se a STRATZ está configurada (há token). */
    public boolean enabled() {
        return stratz != null;
    }

    /** Partidas do herói em cada posição, da mais jogada para a menos; vazio sem token. */
    public List<HeroPositionShare> positions(int heroId) {
        if (!enabled()) {
            return List.of();
        }
        return positionsCache.get(heroId, id -> stratz.positionMatches(id).entrySet().stream()
                .map(e -> new HeroPositionShare(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(HeroPositionShare::matches).reversed()
                        .thenComparingInt(HeroPositionShare::position))
                .toList());
    }

    /** Itens por fase do herói na posição; só chamar com {@link #enabled()}. */
    public HeroItemBuild popular(int heroId, int position) {
        return itemsCache.get(heroId + ":" + position, key -> build(heroId, stratz.positionItems(heroId, position)));
    }

    private HeroItemBuild build(int heroId, PositionItems items) {
        Set<Integer> consumables = constants.items().stream()
                .filter(i -> CONSUMABLES.contains(i.key()))
                .map(GameConstant::id)
                .collect(Collectors.toSet());
        IntPredicate keep = id -> id > 0 && !consumables.contains(id);
        return new HeroItemBuild(heroId, List.of(
                phase("START", items.starting(), id -> id > 0),
                phase("EARLY", inMinutes(items.purchases(), Integer.MIN_VALUE, EARLY_UNTIL), keep),
                phase("MID", inMinutes(items.purchases(), EARLY_UNTIL + 1, MID_UNTIL), keep),
                phase("LATE", inMinutes(items.purchases(), MID_UNTIL + 1, Integer.MAX_VALUE), keep)));
    }

    private static List<Purchase> inMinutes(List<Purchase> purchases, int from, int to) {
        return purchases.stream()
                .filter(p -> p.minute() != null && p.minute() >= from && p.minute() <= to)
                .toList();
    }

    private static Phase phase(String name, List<Purchase> purchases, IntPredicate keep) {
        Map<Integer, Integer> byItem = new HashMap<>();
        purchases.stream().filter(p -> keep.test(p.itemId()))
                .forEach(p -> byItem.merge(p.itemId(), p.matches(), Integer::sum));
        List<ItemCount> top = byItem.entrySet().stream()
                .map(e -> new ItemCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(ItemCount::purchases).reversed()
                        .thenComparingInt(ItemCount::itemId))
                .limit(HeroItemsService.PER_PHASE)
                .toList();
        return new Phase(name, top);
    }
}
