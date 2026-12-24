package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Apaga tudo o que o app guardou de uma conta: Raio-X e diagnósticos, metas, análises e comentários de partida,
 * notas, perfil, tarefas, histórico de medalha, aparelhos do gravador, assinatura, aceite dos termos, mensagens do Fale conosco e as gravações das partidas. O direito de
 * excluir os dados é da LGPD; o que sobra são só os backups, que somem sozinhos em até 30 dias.
 */
@Service
public class AccountDeletionService {

    private static final Logger log = LoggerFactory.getLogger(AccountDeletionService.class);

    /** Na ordem: primeiro o que aponta para outra tabela. */
    private static final String[] DELETES = {
        "delete from match_area_score where account_id = ?",
        "delete from match_review_comment where review_id in (select id from match_review where account_id = ?)",
        "delete from match_review where account_id = ?",
        "delete from focus_goal where diagnosis_id in (select d.id from coach_diagnosis d "
                + "join xray_report r on r.id = d.report_id where r.account_id = ?)",
        "delete from coach_diagnosis where report_id in (select id from xray_report where account_id = ?)",
        "delete from xray_report where account_id = ?",
        "delete from job where account_id = ?",
        "delete from rank_observation where account_id = ?",
        "delete from recorder_device where account_id = ?",
        "delete from recorder_pairing where account_id = ?",
        "delete from player_profile where account_id = ?",
        "delete from assinatura where account_id = ?",
        "delete from aceite_termos where account_id = ?",
        "delete from mensagem_atendimento where account_id = ?",
    };

    private final JdbcTemplate jdbc;
    private final Path recordings;

    @Autowired
    public AccountDeletionService(JdbcTemplate jdbc, JobProperties jobs) {
        this(jdbc, Path.of(jobs.gsiDir()));
    }

    AccountDeletionService(JdbcTemplate jdbc, Path recordings) {
        this.jdbc = jdbc;
        this.recordings = recordings;
    }

    @Transactional
    public void delete(long accountId) {
        int rows = 0;
        for (String sql : DELETES) {
            rows += jdbc.update(sql, accountId);
        }
        deleteRecordings(accountId);
        log.info("Conta {} excluída a pedido do jogador: {} registro(s) apagado(s).", accountId, rows);
    }

    private void deleteRecordings(long accountId) {
        Path dir = recordings.resolve(String.valueOf(accountId));
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path p : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Não deu para apagar as gravações da conta " + accountId, e);
        }
    }
}
