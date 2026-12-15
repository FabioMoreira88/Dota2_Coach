package com.dota2coach.api.service;

import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.FocusGoalChecker;
import com.dota2coach.analysis.metric.ProfileXRay;
import com.dota2coach.api.dto.response.EvolutionResponse;
import com.dota2coach.api.dto.response.EvolutionResponse.GoalHistory;
import com.dota2coach.api.dto.response.EvolutionResponse.MatchScores;
import com.dota2coach.api.dto.response.EvolutionResponse.XRayPoint;
import com.dota2coach.core.enums.FocusMetric;
import com.dota2coach.core.enums.ScoreArea;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.MatchAreaScore;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Séries para a tela de evolução, calculadas a partir do que já está salvo. Não chama OpenDota nem IA. */
@Service
public class EvolutionService {

    private static final Logger log = LoggerFactory.getLogger(EvolutionService.class);

    /** Raio-X mais recentes que entram nos gráficos. */
    static final int MAX_XRAYS = 30;
    /** Partidas comentadas mais recentes que entram nos gráficos. */
    static final int MAX_MATCHES = 50;
    /** Diagnósticos mais recentes cujas metas aparecem no histórico. */
    static final int MAX_DIAGNOSES = 5;

    private final XRayHistoryService history;
    private final MatchReviewService reviews;
    private final ObjectMapper objectMapper;

    public EvolutionService(XRayHistoryService history, MatchReviewService reviews, ObjectMapper objectMapper) {
        this.history = history;
        this.reviews = reviews;
        this.objectMapper = objectMapper;
    }

    private record Loaded(XRayReport report, ProfileXRay xRay) {}

    public EvolutionResponse evolution(long accountId) {
        List<XRayReport> reports = new ArrayList<>(history.history(accountId).stream().limit(MAX_XRAYS).toList());
        reports.sort(Comparator.comparing(XRayReport::getCollectedAt));
        List<Loaded> loaded = reports.stream().map(r -> new Loaded(r, read(r))).filter(l -> l.xRay() != null)
                .toList();
        return new EvolutionResponse(
                loaded.stream().map(EvolutionService::point).toList(),
                matchScores(reviews.scores(accountId), matchInfo(accountId)),
                goals(loaded));
    }

    private static XRayPoint point(Loaded l) {
        ProfileXRay x = l.xRay();
        return new XRayPoint(l.report().getId(), l.report().getCollectedAt(),
                FocusGoalChecker.xRayValue(x, FocusMetric.WIN_RATE, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.GOLD_PER_MIN, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.LAST_HITS_AT_10, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.DEATHS_0_10, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.DEATHS_10_20, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.DEATHS_20_30, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.DEATHS_30_PLUS, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.SECONDS_DEAD, null),
                FocusGoalChecker.xRayValue(x, FocusMetric.KDA, null));
    }

    /** Herói e resultado de cada partida, lidos da análise mais recente dela. */
    record MatchInfo(String heroName, Boolean won) {}

    private Map<Long, MatchInfo> matchInfo(long accountId) {
        Map<Long, MatchInfo> info = new HashMap<>();
        for (MatchReview review : reviews.history(accountId)) {
            info.computeIfAbsent(review.getMatchId(), id -> {
                JsonNode metrics = readTree(review.getMetricsJson());
                JsonNode hero = metrics.path("heroName");
                JsonNode won = metrics.path("won");
                return new MatchInfo(hero.isTextual() ? hero.asText() : null, won.isBoolean() ? won.asBoolean() : null);
            });
        }
        return info;
    }

    private JsonNode readTree(String json) {
        try {
            return json == null ? objectMapper.createObjectNode() : objectMapper.readTree(json);
        } catch (JsonProcessingException e) {
            log.warn("Métricas da análise ilegíveis; a nota sai sem herói e resultado: {}", e.getMessage());
            return objectMapper.createObjectNode();
        }
    }

    /** Uma linha por partida, com as notas do comentário mais recente dela. */
    static List<MatchScores> matchScores(List<MatchAreaScore> scores, Map<Long, MatchInfo> info) {
        Map<Long, Instant> latestByMatch = new HashMap<>();
        scores.forEach(s -> latestByMatch.merge(s.getMatchId(), s.getScoredAt(),
                (a, b) -> a.isAfter(b) ? a : b));
        Map<Long, Map<ScoreArea, MatchAreaScore>> byMatch = scores.stream()
                .filter(s -> s.getScoredAt().equals(latestByMatch.get(s.getMatchId())))
                .collect(Collectors.groupingBy(MatchAreaScore::getMatchId,
                        Collectors.toMap(MatchAreaScore::getArea, s -> s, (a, b) -> a,
                                () -> new EnumMap<>(ScoreArea.class))));
        return byMatch.entrySet().stream()
                .sorted(Comparator.comparing(e -> latestByMatch.get(e.getKey())))
                .skip(Math.max(0, byMatch.size() - MAX_MATCHES))
                .map(e -> {
                    Map<ScoreArea, MatchAreaScore> a = e.getValue();
                    Map<ScoreArea, String> reasons = new EnumMap<>(ScoreArea.class);
                    a.forEach((area, s) -> {
                        if (s.getReason() != null && !s.getReason().isBlank()) {
                            reasons.put(area, s.getReason());
                        }
                    });
                    MatchInfo m = info.getOrDefault(e.getKey(), new MatchInfo(null, null));
                    return new MatchScores(e.getKey(), latestByMatch.get(e.getKey()), m.heroName(), m.won(),
                            score(a, ScoreArea.LANE), score(a, ScoreArea.FIGHTS), score(a, ScoreArea.ITEMS),
                            score(a, ScoreArea.VISION), score(a, ScoreArea.SURVIVAL), reasons);
                })
                .toList();
    }

    private static Integer score(Map<ScoreArea, MatchAreaScore> byArea, ScoreArea area) {
        MatchAreaScore s = byArea.get(area);
        return s == null ? null : s.getScore();
    }

    /** Metas dos últimos diagnósticos, conferidas em cada Raio-X que veio depois do diagnóstico. */
    private List<GoalHistory> goals(List<Loaded> loaded) {
        List<GoalHistory> result = new ArrayList<>();
        int diagnosesSeen = 0;
        for (int i = loaded.size() - 1; i >= 0 && diagnosesSeen < MAX_DIAGNOSES; i--) {
            XRayReport report = loaded.get(i).report();
            if (report.getId() == null) {
                continue;
            }
            List<CoachDiagnosis> diagnoses = history.diagnoses(report.getId());
            if (diagnoses.isEmpty()) {
                continue;
            }
            diagnosesSeen++;
            CoachDiagnosis diagnosis = diagnoses.get(0);
            List<FocusGoal> goals = diagnosis.getId() == null ? List.of() : history.goals(diagnosis.getId());
            List<Loaded> after = loaded.subList(i + 1, loaded.size());
            for (FocusGoal goal : goals) {
                result.add(goalHistory(diagnosis, goal, after));
            }
        }
        result.sort(Comparator.comparing(GoalHistory::diagnosedAt).reversed()
                .thenComparingInt(GoalHistory::ordinal));
        return result;
    }

    private static GoalHistory goalHistory(CoachDiagnosis diagnosis, FocusGoal goal, List<Loaded> after) {
        Instant reachedAt = null;
        FocusGoalCheck last = null;
        for (Loaded l : after) {
            FocusGoalCheck check = FocusGoalChecker.checkXRay(l.xRay(), List.of(goal)).get(0);
            if (reachedAt == null && check.status() == FocusGoalCheck.Status.REACHED) {
                reachedAt = l.report().getCollectedAt();
            }
            last = check;
        }
        return new GoalHistory(diagnosis.getGeneratedAt(), goal.getOrdinal(), goal.getTitle(), goal.getMetric(),
                goal.getHeroName(), goal.getBaseline(), goal.getTarget(), reachedAt,
                last == null ? null : last.current(), last == null ? null : last.status());
    }

    private ProfileXRay read(XRayReport report) {
        try {
            return objectMapper.readerFor(ProfileXRay.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(report.getMetricsJson());
        } catch (JsonProcessingException | RuntimeException e) {
            log.warn("Raio-X {} ilegível; fica fora da evolução: {}", report.getId(), e.getMessage());
            return null;
        }
    }
}
