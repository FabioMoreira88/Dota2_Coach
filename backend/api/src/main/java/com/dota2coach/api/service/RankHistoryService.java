package com.dota2coach.api.service;

import com.dota2coach.api.dto.response.RankHistoryResponse;
import com.dota2coach.api.dto.response.RankHistoryResponse.MmrPoint;
import com.dota2coach.api.dto.response.RankHistoryResponse.RankPoint;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.RankObservation;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.repository.RankObservationRepository;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Histórico de classificação. A Valve não expõe o histórico de medalhas, então ele é montado com o que o app viu:
 * a medalha de cada Raio-X salvo e a medalha gravada sempre que muda ao abrir o app. O MMR antigo da OpenDota entra
 * à parte, quando a conta tem.
 */
@Service
public class RankHistoryService {

    private static final Logger log = LoggerFactory.getLogger(RankHistoryService.class);

    private final RankObservationRepository observations;
    private final XRayHistoryService xRays;
    private final PlayerDataService players;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public RankHistoryService(RankObservationRepository observations, XRayHistoryService xRays,
            PlayerDataService players, ObjectMapper objectMapper, Clock clock) {
        this.observations = observations;
        this.xRays = xRays;
        this.players = players;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /** Grava a medalha atual se ela mudou desde a última gravada (ou se é a primeira). */
    @Transactional
    public void record(long accountId, Integer rankTier, Integer leaderboardRank) {
        if (rankTier == null || rankTier < 10) {
            return;
        }
        Optional<RankObservation> last = observations.findTopByAccountIdOrderByObservedAtDesc(accountId);
        boolean changed = last.map(l -> l.getRankTier() != rankTier
                || !Objects.equals(l.getLeaderboardRank(), leaderboardRank)).orElse(true);
        if (changed) {
            observations.save(new RankObservation(accountId, rankTier, leaderboardRank, clock.instant()));
        }
    }

    public RankHistoryResponse history(long accountId) {
        List<RankPoint> points = new ArrayList<>();
        observations.findByAccountIdOrderByObservedAt(accountId).forEach(o ->
                points.add(new RankPoint(o.getObservedAt(), o.getRankTier(), o.getLeaderboardRank())));
        for (XRayReport report : xRays.history(accountId)) {
            Integer tier = rankTier(report);
            if (tier != null && tier >= 10) {
                points.add(new RankPoint(report.getCollectedAt(), tier, null));
            }
        }
        points.sort(Comparator.comparing(RankPoint::at));
        List<RankPoint> changes = new ArrayList<>();
        for (RankPoint p : points) {
            RankPoint previous = changes.isEmpty() ? null : changes.get(changes.size() - 1);
            if (previous == null || previous.rankTier() != p.rankTier()) {
                changes.add(p);
            }
        }
        return new RankHistoryResponse(changes, mmr(accountId));
    }

    private List<MmrPoint> mmr(long accountId) {
        try {
            return players.ratings(accountId).stream().map(r -> new MmrPoint(r.at(), r.solo(), r.party())).toList();
        } catch (ExternalServiceUnavailableException e) {
            log.warn("MMR antigo da conta {} indisponível: {}", accountId, e.getMessage());
            return List.of();
        }
    }

    /** Só o campo rankTier do Raio-X salvo; não precisa ler o Raio-X inteiro. */
    private Integer rankTier(XRayReport report) {
        try {
            JsonNode tier = objectMapper.readTree(report.getMetricsJson()).path("rankTier");
            return tier.isInt() ? tier.intValue() : null;
        } catch (JsonProcessingException | RuntimeException e) {
            return null;
        }
    }
}
