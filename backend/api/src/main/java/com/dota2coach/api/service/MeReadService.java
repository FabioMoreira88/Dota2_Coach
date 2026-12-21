package com.dota2coach.api.service;

import com.dota2coach.analysis.evolution.AreaTrendCalculator;
import com.dota2coach.analysis.evolution.FocusGoalCheck;
import com.dota2coach.analysis.evolution.FocusGoalChecker;
import com.dota2coach.analysis.evolution.XRayEvolution;
import com.dota2coach.analysis.evolution.XRayEvolutionCalculator;
import com.dota2coach.analysis.metric.ProfileXRay;
import com.dota2coach.api.dto.response.MatchReviewDetailResponse;
import com.dota2coach.api.dto.response.MatchReviewDetailResponse.CommentResponse;
import com.dota2coach.api.dto.response.MatchReviewDetailResponse.ScoreResponse;
import com.dota2coach.api.dto.response.MatchReviewSummaryResponse;
import com.dota2coach.api.dto.response.PainelResponse;
import com.dota2coach.api.dto.response.XRayDetailResponse;
import com.dota2coach.api.dto.response.XRayDetailResponse.DiagnosisResponse;
import com.dota2coach.api.dto.response.XRayDetailResponse.GoalResponse;
import com.dota2coach.api.dto.response.XRaySummaryResponse;
import com.dota2coach.core.model.CoachDiagnosis;
import com.dota2coach.core.model.FocusGoal;
import com.dota2coach.core.model.MatchReview;
import com.dota2coach.core.model.MatchReviewComment;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.service.MatchReviewService;
import com.dota2coach.core.service.PlayerProfileService;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Leitura do que já está salvo da conta logada, no formato da API. Nada aqui chama a OpenDota ou a IA. */
@Service
public class MeReadService {

    private static final Logger log = LoggerFactory.getLogger(MeReadService.class);

    /** Partidas analisadas que o painel mostra. */
    static final int RECENT_REVIEWS = 5;

    private final XRayHistoryService history;
    private final MatchReviewService reviews;
    private final PlayerProfileService profiles;
    private final ObjectMapper objectMapper;

    public MeReadService(XRayHistoryService history, MatchReviewService reviews, PlayerProfileService profiles,
            ObjectMapper objectMapper) {
        this.history = history;
        this.reviews = reviews;
        this.profiles = profiles;
        this.objectMapper = objectMapper;
    }

    public PainelResponse painel(long accountId) {
        XRayReport latest = history.latest(accountId).orElse(null);
        CoachDiagnosis diagnosis = history.latestDiagnosis(accountId).orElse(null);
        List<FocusGoalCheck> goals = List.of();
        if (latest != null && diagnosis != null && diagnosis.getId() != null) {
            ProfileXRay xRay = readXRay(latest);
            if (xRay != null) {
                goals = FocusGoalChecker.checkXRay(xRay, history.goals(diagnosis.getId()));
            }
        }
        return new PainelResponse(
                profiles.position(accountId).orElse(null),
                latest == null ? null : summary(latest),
                diagnosis == null ? null : diagnosis.getGeneratedAt(),
                goals,
                AreaTrendCalculator.trends(reviews.scores(accountId), null),
                latestReviews(accountId).stream().limit(RECENT_REVIEWS).map(this::summary).toList());
    }

    /** Raio-X da conta, do mais recente para o mais antigo. */
    public List<XRaySummaryResponse> xRays(long accountId) {
        return history.history(accountId).stream().map(this::summary).toList();
    }

    public Optional<XRayDetailResponse> xRay(long accountId, long reportId) {
        return history.report(accountId, reportId).map(report -> {
            List<CoachDiagnosis> diagnoses = report.getId() == null ? List.of() : history.diagnoses(report.getId());
            CoachDiagnosis d = diagnoses.isEmpty() ? null : diagnoses.get(0);
            DiagnosisResponse diagnosis = d == null ? null : new DiagnosisResponse(d.getGeneratedAt(),
                    d.getProvider(), d.getModel(), d.getText(),
                    d.getId() == null ? List.of() : history.goals(d.getId()).stream().map(MeReadService::goal).toList());
            Comparison comparison = comparison(accountId, report);
            return new XRayDetailResponse(summary(report, !diagnoses.isEmpty()), json(report.getMetricsJson()),
                    report.getMarkdown(), diagnosis, comparison.evolution(), comparison.goals());
        });
    }

    private record Comparison(XRayEvolution evolution, List<FocusGoalCheck> goals) {
        static final Comparison NONE = new Comparison(null, List.of());
    }

    /**
     * O mesmo recorte que o relatório usou ao ser gerado: compara com o Raio-X do último diagnóstico anterior e
     * confere as metas dele; sem diagnóstico anterior, compara com o Raio-X anterior.
     */
    private Comparison comparison(long accountId, XRayReport report) {
        ProfileXRay current = readXRay(report);
        if (current == null) {
            return Comparison.NONE;
        }
        List<XRayReport> older = history.history(accountId).stream()
                .filter(r -> r.getCollectedAt().isBefore(report.getCollectedAt())).toList();
        if (older.isEmpty()) {
            return Comparison.NONE;
        }
        CoachDiagnosis previousDiagnosis = null;
        XRayReport base = older.get(0);
        for (XRayReport r : older) {
            List<CoachDiagnosis> found = r.getId() == null ? List.of() : history.diagnoses(r.getId());
            if (!found.isEmpty()) {
                previousDiagnosis = found.get(0);
                base = r;
                break;
            }
        }
        ProfileXRay before = readXRay(base);
        XRayEvolution evolution = before == null ? null : XRayEvolutionCalculator.compare(before, current)
                .sinceDiagnosis(previousDiagnosis != null);
        List<FocusGoalCheck> goals = previousDiagnosis == null || previousDiagnosis.getId() == null ? List.of()
                : FocusGoalChecker.checkXRay(current, history.goals(previousDiagnosis.getId()));
        return new Comparison(evolution, goals);
    }

    /** Partidas analisadas, uma por partida (a análise mais recente), da mais recente para a mais antiga. */
    public List<MatchReviewSummaryResponse> matchReviews(long accountId) {
        return latestReviews(accountId).stream().map(this::summary).toList();
    }

    public Optional<MatchReviewDetailResponse> matchReview(long accountId, long matchId) {
        return latestReviews(accountId).stream().filter(r -> r.getMatchId() == matchId).findFirst().map(review -> {
            List<MatchReviewComment> comments = review.getId() == null ? List.of() : reviews.comments(review.getId());
            MatchReviewComment c = comments.isEmpty() ? null : comments.get(0);
            CommentResponse comment = c == null ? null : new CommentResponse(c.getGeneratedAt(), c.getProvider(),
                    c.getModel(), c.getText(), c.getId() == null ? List.of()
                            : reviews.scoresOfComment(c.getId()).stream()
                                    .map(s -> new ScoreResponse(s.getArea(), s.getScore(), s.getReason())).toList());
            return new MatchReviewDetailResponse(summary(review, !comments.isEmpty()),
                    json(review.getMetricsJson()), review.getMarkdown(), comment);
        });
    }

    private List<MatchReview> latestReviews(long accountId) {
        Map<Long, MatchReview> byMatch = new LinkedHashMap<>();
        reviews.history(accountId).forEach(r -> byMatch.putIfAbsent(r.getMatchId(), r));
        return List.copyOf(byMatch.values());
    }

    private XRaySummaryResponse summary(XRayReport report) {
        return summary(report, report.getId() != null && !history.diagnoses(report.getId()).isEmpty());
    }

    private XRaySummaryResponse summary(XRayReport report, boolean diagnosed) {
        return new XRaySummaryResponse(report.getId() == null ? 0 : report.getId(), report.getCollectedAt(),
                report.getPosition(), report.getRecentWindow(), diagnosed, highlights(json(report.getMetricsJson())));
    }

    /** Medalha, vitórias, KDA, ouro por minuto e os heróis mais jogados, lidos do JSON salvo do Raio-X. */
    static XRaySummaryResponse.Highlights highlights(JsonNode metrics) {
        if (metrics == null || !metrics.isObject() || metrics.isEmpty()) {
            return null;
        }
        JsonNode recent = metrics.path("overview").path("recent");
        JsonNode latest = metrics.path("fundamentals").path("latest");
        boolean temPartidas = latest.path("matches").asInt(0) > 0;
        List<JsonNode> ordenados = new ArrayList<>();
        metrics.path("heroes").forEach(ordenados::add);
        ordenados.sort(Comparator.comparingInt((JsonNode h) -> h.path("recent").path("games").asInt(0))
                .reversed());
        List<Integer> top = ordenados.stream().filter(h -> h.path("heroId").isNumber())
                .map(h -> h.path("heroId").asInt()).limit(3).toList();
        return new XRaySummaryResponse.Highlights(intOrNull(metrics.path("rankTier")),
                intOrNull(recent.path("games")), intOrNull(recent.path("wins")),
                temPartidas ? doubleOrNull(latest.path("kda")) : null,
                temPartidas ? doubleOrNull(latest.path("goldPerMin")) : null, top);
    }

    private static Integer intOrNull(JsonNode n) {
        return n.isNumber() ? n.asInt() : null;
    }

    private static Double doubleOrNull(JsonNode n) {
        return n.isNumber() ? n.asDouble() : null;
    }

    private MatchReviewSummaryResponse summary(MatchReview review) {
        return summary(review, review.getId() != null && !reviews.comments(review.getId()).isEmpty());
    }

    private MatchReviewSummaryResponse summary(MatchReview review, boolean commented) {
        JsonNode metrics = json(review.getMetricsJson());
        JsonNode hero = metrics.path("heroName");
        JsonNode won = metrics.path("won");
        return new MatchReviewSummaryResponse(review.getMatchId(), review.getAnalyzedAt(), review.getPosition(),
                review.isReplayParsed(), hero.isTextual() ? hero.asText() : null,
                won.isBoolean() ? won.asBoolean() : null, commented);
    }

    private static GoalResponse goal(FocusGoal g) {
        return new GoalResponse(g.getOrdinal(), g.getTitle(), g.getMetric(), g.getMetric().label(), g.getHeroName(),
                g.getBaseline(), g.getTarget(), g.getMetric().higherIsBetter());
    }

    private JsonNode json(String text) {
        try {
            return objectMapper.readTree(text);
        } catch (JsonProcessingException e) {
            log.warn("Métricas salvas ilegíveis; a resposta vai sem elas: {}", e.getMessage());
            return objectMapper.createObjectNode();
        }
    }

    /** Raio-X salvo; um formato antigo que não dá para ler fica de fora das metas, sem derrubar o painel. */
    private ProfileXRay readXRay(XRayReport report) {
        try {
            return objectMapper.readerFor(ProfileXRay.class)
                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .readValue(report.getMetricsJson());
        } catch (JsonProcessingException | RuntimeException e) {
            log.warn("Raio-X {} ilegível; o painel sai sem as metas conferidas: {}", report.getId(), e.getMessage());
            return null;
        }
    }
}
