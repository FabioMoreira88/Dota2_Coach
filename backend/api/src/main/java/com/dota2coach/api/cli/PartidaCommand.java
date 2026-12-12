package com.dota2coach.api.cli;

import com.dota2coach.api.config.PartidaProperties;
import com.dota2coach.api.service.MatchAnalysisService;
import com.dota2coach.core.model.MatchReviewComment;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Analisa uma partida escolhida ao subir a aplicação com {@code --dota2coach.partida.match-id=...} e
 * {@code --dota2coach.partida.account-id=...}, comparando com o último Raio-X salvo da conta, e guarda a análise no
 * histórico. Com {@code --dota2coach.partida.comment=true}, o coach comenta a partida.
 * Com {@code --spring.main.web-application-type=none} a aplicação termina ao final.
 */
@Component
@ConditionalOnProperty(prefix = "dota2coach.partida", name = "match-id")
public class PartidaCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PartidaCommand.class);

    private final MatchAnalysisService analysis;
    private final PartidaProperties properties;

    public PartidaCommand(MatchAnalysisService analysis, PartidaProperties properties) {
        this.analysis = analysis;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.accountId() == null) {
            throw new IllegalStateException("Informe a conta com --dota2coach.partida.account-id=...");
        }
        if (properties.position() == null) {
            log.warn("Partida: posição principal não informada. Use --dota2coach.partida.position=mid (ou carry,"
                    + " offlane, soft-support, hard-support).");
        }
        MatchAnalysisService.Analyzed analyzed = analysis.analyze(properties.matchId(), properties.accountId(),
                properties.position(), Path.of(properties.gsiDir()), step -> {});
        Path output = ReportFiles.write(Path.of(properties.resolvedOutput()), analyzed.review().getMarkdown());
        log.info("Partida: relatório salvo em {}", output);

        if (properties.comment()) {
            if (analyzed.canComment()) {
                MatchReviewComment comment = analysis.comment(analyzed, properties.coachProvider(), step -> {});
                Path file = output.resolveSibling("comentario-" + output.getFileName());
                log.info("Partida: comentário do coach salvo em {}", ReportFiles.write(file, comment.getText() + "\n"));
            } else {
                log.warn("Partida: sem replay analisado o coach teria só o resumo; o comentário fica para quando"
                        + " você rodar de novo, com o replay pronto.");
            }
        }
    }
}
