package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Quanto a IA já gastou no mês, em dólares, somando o custo guardado de cada diagnóstico do Raio-X e de cada
 * comentário de partida. Serve para o orçamento mensal por conta e do app inteiro.
 */
@Service
public class AiBudgetService {

    private static final String DIAGNOSES = "select coalesce(sum(d.cost_usd), 0) from coach_diagnosis d "
            + "join xray_report r on r.id = d.report_id where d.generated_at >= ?";
    private static final String COMMENTS = "select coalesce(sum(c.cost_usd), 0) from match_review_comment c "
            + "join match_review m on m.id = c.review_id where c.generated_at >= ?";

    private final JdbcTemplate jdbc;
    private final JobProperties properties;
    private final Clock clock;

    public AiBudgetService(JdbcTemplate jdbc, JobProperties properties, Clock clock) {
        this.jdbc = jdbc;
        this.properties = properties;
        this.clock = clock;
    }

    /** Gasto do mês com a conta. */
    public BigDecimal spentThisMonth(long accountId) {
        Timestamp since = Timestamp.from(startOfMonth());
        return sum(DIAGNOSES + " and r.account_id = ?", since, accountId)
                .add(sum(COMMENTS + " and m.account_id = ?", since, accountId));
    }

    /** Gasto do mês com o app inteiro. */
    public BigDecimal spentThisMonth() {
        Timestamp since = Timestamp.from(startOfMonth());
        return sum(DIAGNOSES, since).add(sum(COMMENTS, since));
    }

    /** Se a conta já gastou o teto do mês, que vem do plano dela. */
    public boolean accountBudgetReached(long accountId, double tetoUsd) {
        return spentThisMonth(accountId).doubleValue() >= tetoUsd;
    }

    public boolean globalBudgetReached() {
        return spentThisMonth().doubleValue() >= properties.aiMonthlyBudgetUsd();
    }

    private BigDecimal sum(String sql, Object... args) {
        BigDecimal value = jdbc.queryForObject(sql, BigDecimal.class, args);
        return value == null ? BigDecimal.ZERO : value;
    }

    private Instant startOfMonth() {
        return LocalDate.now(clock.withZone(properties.zone())).withDayOfMonth(1).atStartOfDay(properties.zone())
                .toInstant();
    }
}
