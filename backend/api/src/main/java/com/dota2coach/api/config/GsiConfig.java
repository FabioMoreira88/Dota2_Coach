package com.dota2coach.api.config;

import com.dota2coach.collector.gsi.GsiRecorder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Liga o gravador do GSI quando {@code dota2coach.gsi.enabled=true}. */
@Configuration
@EnableConfigurationProperties(GsiProperties.class)
@ConditionalOnProperty(prefix = "dota2coach.gsi", name = "enabled", havingValue = "true")
public class GsiConfig {

    @Bean(destroyMethod = "close")
    public GsiRecorder gsiRecorder(GsiProperties properties, ObjectMapper objectMapper, Clock clock) {
        if (properties.accountId() == null) {
            throw new IllegalStateException("Informe a conta com --dota2coach.gsi.account-id=...");
        }
        return new GsiRecorder(objectMapper, Path.of(properties.output()), properties.token(),
                properties.accountId(), clock, properties.idleTimeout());
    }
}
