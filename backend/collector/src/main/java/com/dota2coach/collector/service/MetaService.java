package com.dota2coach.collector.service;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroStatsResponse;
import com.dota2coach.collector.dto.opendota.OpenDotaPatchConstant;
import com.dota2coach.collector.mapper.OpenDotaReferenceMapper;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.CurrentMeta.HeroStats;
import com.github.benmanes.caffeine.cache.Cache;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Meta do patch atual a partir das estatísticas públicas da OpenDota (partidas ranqueadas recentes e
 * jogos profissionais). Fica em cache por algumas horas, pois os números mudam devagar.
 */
public class MetaService {

    private static final String KEY = "meta";

    private final OpenDotaClient openDotaClient;
    private final Cache<String, CurrentMeta> cache;

    public MetaService(OpenDotaClient openDotaClient, Cache<String, CurrentMeta> cache) {
        this.openDotaClient = openDotaClient;
        this.cache = cache;
    }

    public CurrentMeta current() {
        return cache.get(KEY, key -> load());
    }

    private CurrentMeta load() {
        List<HeroStats> heroes = openDotaClient.getHeroStats().stream()
                .filter(h -> h != null && h.id() > 0)
                .map(MetaService::toStats)
                .sorted(Comparator.comparingInt(HeroStats::heroId))
                .toList();
        Optional<OpenDotaPatchConstant> patch = OpenDotaReferenceMapper.currentPatch(openDotaClient.getPatches());
        return new CurrentMeta(
                patch.map(OpenDotaPatchConstant::name).orElse(null),
                patch.map(OpenDotaReferenceMapper::patchDate).orElse(null),
                heroes);
    }

    private static HeroStats toStats(OpenDotaHeroStatsResponse h) {
        List<Integer> picks = new ArrayList<>(CurrentMeta.BRACKETS);
        List<Integer> wins = new ArrayList<>(CurrentMeta.BRACKETS);
        for (int bracket = 1; bracket <= CurrentMeta.BRACKETS; bracket++) {
            picks.add(h.bracketPicks().getOrDefault(bracket, 0));
            wins.add(h.bracketWins().getOrDefault(bracket, 0));
        }
        return new HeroStats(h.id(), picks, wins, h.proPick(), h.proWin(), h.proBan());
    }
}
