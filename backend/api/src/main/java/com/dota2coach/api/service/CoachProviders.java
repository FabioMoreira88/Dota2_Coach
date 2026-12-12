package com.dota2coach.api.service;

import com.dota2coach.api.config.CoachConfig.CoachClientFactory;
import com.dota2coach.api.config.CoachProperties;
import com.dota2coach.coachai.client.CoachModelClient;
import com.dota2coach.coachai.client.CoachReply;
import com.dota2coach.coachai.prompt.CoachPrompt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

/** Escolhe o provedor de IA configurado e calcula o custo de cada resposta. */
@Component
public class CoachProviders {

    private final CoachProperties properties;
    private final CoachClientFactory factory;

    public CoachProviders(CoachProperties properties, CoachClientFactory factory) {
        this.properties = properties;
        this.factory = factory;
    }

    /** Falha com mensagem clara se o provedor não existe ou está sem chave, antes de gastar qualquer coisa. */
    public CoachProperties.Provider require(String name) {
        CoachProperties.Provider provider = properties.providers().get(name);
        if (provider == null) {
            throw new IllegalStateException("Provedor de IA '" + name + "' não está em dota2coach.coach.providers");
        }
        if (provider.apiKeyRequired() && !provider.hasApiKey()) {
            throw new IllegalStateException("Falta a chave do provedor '" + name + "' no .env");
        }
        return provider;
    }

    public Generated generate(String name, CoachPrompt prompt) {
        CoachProperties.Provider provider = require(name);
        CoachModelClient client = factory.apply(name, provider);
        CoachReply reply = client.generate(prompt);
        BigDecimal cost = BigDecimal.valueOf(provider.pricing().cost(reply.inputTokens(), reply.outputTokens()))
                .setScale(4, RoundingMode.HALF_UP);
        return new Generated(reply, cost);
    }

    /** Resposta da IA com o custo estimado em dólares. */
    public record Generated(CoachReply reply, BigDecimal cost) {}
}
