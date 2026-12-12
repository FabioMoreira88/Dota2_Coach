package com.dota2coach.api.cli;

import com.dota2coach.api.config.RaioXProperties;
import com.dota2coach.api.service.XRayGenerationService;
import com.dota2coach.core.model.CoachDiagnosis;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Gera o relatório Raio-X em Markdown ao subir a aplicação com {@code --dota2coach.raio-x.account-id=...}, salva no
 * histórico e, com {@code --dota2coach.raio-x.diagnose=true}, gera e salva o diagnóstico do coach.
 * Com {@code --spring.main.web-application-type=none} a aplicação termina ao final.
 */
@Component
@ConditionalOnProperty(prefix = "dota2coach.raio-x", name = "account-id")
public class RaioXCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RaioXCommand.class);

    private final XRayGenerationService generation;
    private final RaioXProperties properties;

    public RaioXCommand(XRayGenerationService generation, RaioXProperties properties) {
        this.generation = generation;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.position() == null) {
            log.warn("Raio-X: posição principal não informada. Use --dota2coach.raio-x.position=mid (ou carry,"
                    + " offlane, soft-support, hard-support) para o coach focar na sua posição.");
        }
        XRayGenerationService.Generated generated = generation.generate(properties.accountId(),
                properties.position(), properties.parseLimit(), step -> {});
        Path output = ReportFiles.write(Path.of(properties.resolvedOutput()), generated.report().getMarkdown());
        log.info("Raio-X: relatório salvo em {}", output);

        if (properties.diagnose()) {
            CoachDiagnosis diagnosis = generation.diagnose(generated, properties.coachProvider(), step -> {});
            Path file = output.resolveSibling(output.getFileName().toString().replace("raio-x-", "diagnostico-"));
            if (file.equals(output)) {
                file = output.resolveSibling("diagnostico-" + output.getFileName());
            }
            log.info("Diagnóstico: salvo em {}", ReportFiles.write(file, diagnosis.getText() + "\n"));
        }
    }
}
