package com.dota2coach.api.config;

import com.dota2coach.api.service.Avisos;
import com.dota2coach.api.service.AvisosTelegram;
import java.time.Duration;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Avisos pelo Telegram, mandados fora da requisição para um Telegram lento não atrasar ninguém. */
@Configuration
@EnableConfigurationProperties(AvisosProperties.class)
public class AvisosConfig {

    @Bean
    public Avisos avisos(RestClient.Builder builder, AvisosProperties properties) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(5));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        return new AvisosTelegram(builder.clone().requestFactory(fabrica), properties,
                Executors.newVirtualThreadPerTaskExecutor());
    }
}
