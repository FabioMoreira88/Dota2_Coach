package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Excluir a conta apaga tudo dela no banco de teste (H2 com as migrações) e as gravações, sem tocar nas outras. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class AccountDeletionServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final long OTHER = 111L;
    private static final Timestamp NOW = Timestamp.from(Instant.parse("2026-12-22T14:00:00Z"));

    @Autowired
    private JdbcTemplate jdbc;

    @TempDir
    Path dir;

    private void seed(long account) {
        jdbc.update("insert into xray_report (account_id, position, collected_at, recent_window, metrics_json, "
                + "markdown) values (?, 'MID', ?, 20, '{}', '')", account, NOW);
        long report = jdbc.queryForObject("select max(id) from xray_report", Long.class);
        jdbc.update("insert into coach_diagnosis (report_id, provider, model, generated_at, input_tokens, "
                + "output_tokens, cost_usd, text) values (?, 'claude', 'm', ?, 1, 1, 0.1, '')", report, NOW);
        long diagnosis = jdbc.queryForObject("select max(id) from coach_diagnosis", Long.class);
        jdbc.update("insert into focus_goal (diagnosis_id, ordinal, title, metric, target) values (?, 1, 't', 'm', 1)",
                diagnosis);
        jdbc.update("insert into match_review (account_id, match_id, analyzed_at, replay_parsed, metrics_json, "
                + "markdown) values (?, 1, ?, false, '{}', '')", account, NOW);
        long review = jdbc.queryForObject("select max(id) from match_review", Long.class);
        jdbc.update("insert into match_review_comment (review_id, provider, model, generated_at, input_tokens, "
                + "output_tokens, cost_usd, text) values (?, 'claude', 'm', ?, 1, 1, 0.1, '')", review, NOW);
        long comment = jdbc.queryForObject("select max(id) from match_review_comment", Long.class);
        jdbc.update("insert into match_area_score (comment_id, account_id, match_id, scored_at, area, score) "
                + "values (?, ?, 1, ?, 'LANE', 5)", comment, account, NOW);
        jdbc.update("insert into player_profile (account_id, position, updated_at) values (?, 'MID', ?)", account, NOW);
        jdbc.update("insert into job (account_id, type, status, uses_ai, created_at) values (?, 'RAIO_X', 'DONE', "
                + "true, ?)", account, NOW);
        jdbc.update("insert into rank_observation (account_id, rank_tier, observed_at) values (?, 53, ?)", account,
                NOW);
        jdbc.update("insert into assinatura (account_id, plano, status, provedor, inicio, renovacao_automatica, "
                + "atualizada_em) values (?, 'PRO', 'ATIVA', 'manual', ?, false, ?)", account, NOW, NOW);
    }

    private int rows(long account) {
        return jdbc.queryForObject("select (select count(*) from xray_report where account_id = ?) "
                + "+ (select count(*) from match_review where account_id = ?) "
                + "+ (select count(*) from match_area_score where account_id = ?) "
                + "+ (select count(*) from player_profile where account_id = ?) "
                + "+ (select count(*) from job where account_id = ?) "
                + "+ (select count(*) from rank_observation where account_id = ?) "
                + "+ (select count(*) from assinatura where account_id = ?)", Integer.class,
                account, account, account, account, account, account, account);
    }

    @Test
    void apagaTudoDaContaESoDela() throws Exception {
        seed(ACCOUNT);
        seed(OTHER);
        Path recording = Files.createDirectories(dir.resolve(String.valueOf(ACCOUNT))).resolve("1.jsonl.gz");
        Files.writeString(recording, "x");
        Path otherRecording = Files.createDirectories(dir.resolve(String.valueOf(OTHER))).resolve("2.jsonl.gz");
        Files.writeString(otherRecording, "y");

        new AccountDeletionService(jdbc, dir).delete(ACCOUNT);

        assertThat(rows(ACCOUNT)).isZero();
        assertThat(rows(OTHER)).isEqualTo(7);
        assertThat(jdbc.queryForObject("select count(*) from coach_diagnosis", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from focus_goal", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from match_review_comment", Integer.class)).isEqualTo(1);
        assertThat(dir.resolve(String.valueOf(ACCOUNT))).doesNotExist();
        assertThat(otherRecording).exists();
    }
}
