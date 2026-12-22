package com.dota2coach.api.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Fila dos jobs: poucos ao mesmo tempo, porque cada um chama a OpenDota várias vezes. */
@Configuration
@EnableConfigurationProperties({JobProperties.class, RecordingProperties.class, PlanoProperties.class,
        LancamentoProperties.class})
public class JobConfig {

    @Bean
    public ThreadPoolTaskExecutor jobExecutor(JobProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.threads());
        executor.setMaxPoolSize(properties.threads());
        executor.setThreadNamePrefix("job-");
        executor.setWaitForTasksToCompleteOnShutdown(false);
        return executor;
    }
}
