package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroConstant;
import com.dota2coach.collector.dto.opendota.OpenDotaPatchConstant;
import com.dota2coach.core.model.game.HeroHistory;
import com.dota2coach.core.model.game.HeroHistory.AbilityChange;
import com.dota2coach.core.model.game.HeroHistory.PatchChange;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Histórico de um herói nos patches, pelas notas de patch da OpenDota (desde o 7.06d). Conta quantas notas cada parte
 * do herói teve em cada patch; não guarda o texto das notas. Fica em cache por um dia.
 */
public class HeroHistoryService {

    private static final String HERO_PREFIX = "npc_dota_hero_";

    private final OpenDotaClient openDota;
    private final Cache<Integer, Optional<HeroHistory>> cache;
    private final Cache<String, Map<String, JsonNode>> notesCache;

    public HeroHistoryService(OpenDotaClient openDota, Cache<Integer, Optional<HeroHistory>> cache,
            Cache<String, Map<String, JsonNode>> notesCache) {
        this.openDota = openDota;
        this.cache = cache;
        this.notesCache = notesCache;
    }

    public Optional<HeroHistory> history(int heroId) {
        return cache.get(heroId, this::load);
    }

    private Optional<HeroHistory> load(int heroId) {
        OpenDotaHeroConstant hero = openDota.getHeroConstants().get(String.valueOf(heroId));
        if (hero == null || hero.name() == null) {
            return Optional.empty();
        }
        String key = hero.name().replace(HERO_PREFIX, "");
        Map<String, String> dates = new HashMap<>();
        for (OpenDotaPatchConstant p : openDota.getPatches()) {
            if (p != null && p.name() != null) {
                dates.put(p.name(), p.date());
            }
        }
        List<PatchChange> patches = new ArrayList<>();
        for (Map.Entry<String, JsonNode> patch : notesCache.get("all", k -> openDota.getPatchNotes()).entrySet()) {
            JsonNode notes = patch.getValue().path("heroes").path(key);
            if (notes.isMissingNode() || notes.isNull()) {
                continue;
            }
            String name = patch.getKey().replace('_', '.');
            PatchChange change = change(name, dates.get(name.replaceAll("[a-z]+$", "")), notes);
            if (change.total() > 0) {
                patches.add(change);
            }
        }
        return Optional.of(new HeroHistory(heroId, key, patches));
    }

    static PatchChange change(String patch, String date, JsonNode notes) {
        if (notes.isArray()) {
            int general = count(notes);
            return new PatchChange(patch, date, general, general, 0, 0, 0, List.of());
        }
        int general = 0;
        int talents = 0;
        int innate = 0;
        int facets = 0;
        Map<String, Integer> abilities = new LinkedHashMap<>();
        for (Map.Entry<String, JsonNode> part : notes.properties()) {
            String name = part.getKey();
            int n = count(part.getValue());
            if (n == 0 || name.endsWith("Title")) {
                continue;
            }
            if (name.equals("talents")) {
                talents += n;
            } else if (name.startsWith("hero_innate") || name.contains("_innate_")) {
                innate += n;
            } else if (name.startsWith("hero_facet")) {
                facets += n;
            } else if (name.equals("general") || name.equals("info")) {
                general += n;
            } else {
                abilities.merge(name.replaceAll("_info$", ""), n, Integer::sum);
            }
        }
        List<AbilityChange> list = abilities.entrySet().stream()
                .map(e -> new AbilityChange(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(AbilityChange::changes).reversed())
                .toList();
        int total = general + talents + innate + facets + list.stream().mapToInt(AbilityChange::changes).sum();
        return new PatchChange(patch, date, total, general, talents, innate, facets, list);
    }

    /** Quantas notas de texto há no nó, descendo em listas e mapas. */
    private static int count(JsonNode node) {
        if (node == null) {
            return 0;
        }
        if (node.isTextual()) {
            return node.asText().isBlank() ? 0 : 1;
        }
        int n = 0;
        for (JsonNode child : node) {
            n += count(child);
        }
        return n;
    }
}
