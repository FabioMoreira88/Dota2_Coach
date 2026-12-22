package com.dota2coach.api.config;

import com.dota2coach.api.service.StripeGateway;
import com.dota2coach.api.service.StripeHttpGateway;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** Cobrança pela Stripe; sem a chave no .env, o gateway existe mas o serviço recusa antes de chamar. */
@Configuration
@EnableConfigurationProperties(StripeProperties.class)
public class StripeConfig {

    @Bean
    public StripeGateway stripeGateway(RestClient.Builder builder, StripeProperties properties) {
        return new StripeHttpGateway(builder.clone(), properties);
    }
}
