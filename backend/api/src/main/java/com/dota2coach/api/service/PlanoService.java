package com.dota2coach.api.service;

import com.dota2coach.api.config.PlanoProperties;
import com.dota2coach.api.config.PlanoProperties.Limites;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AssinaturaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

/** Diz em que plano cada conta está agora e o que ele libera. */
@Service
public class PlanoService {

    private final AssinaturaRepository assinaturas;
    private final PlanoProperties properties;
    private final Clock clock;

    public PlanoService(AssinaturaRepository assinaturas, PlanoProperties properties, Clock clock) {
        this.assinaturas = assinaturas;
        this.properties = properties;
        this.clock = clock;
    }

    /** Plano que vale agora: o da assinatura, se ainda estiver no período pago, ou o Grátis. */
    public Plano planoAtual(long accountId) {
        return assinaturas.findById(accountId).filter(this::valeAgora).map(Assinatura::getPlano)
                .orElse(Plano.GRATIS);
    }

    public Limites limites(long accountId) {
        return properties.de(planoAtual(accountId));
    }

    /** Recusa quem não tem a gravação no plano. */
    public void exigirGravacao(long accountId) {
        if (!limites(accountId).gravacao()) {
            throw new PlanoInsuficienteException(
                    "A gravação da partida faz parte do Pro. Assine para conectar o app de gravação.");
        }
    }

    private boolean valeAgora(Assinatura a) {
        Instant agora = clock.instant();
        Instant fim = a.getFimPeriodo();
        return switch (a.getStatus()) {
            case ATIVA, CANCELADA -> fim == null || agora.isBefore(fim);
            case PAGAMENTO_PENDENTE -> fim == null
                    || agora.isBefore(fim.plus(Duration.ofDays(properties.carenciaDias())));
            case ENCERRADA -> false;
        };
    }
}
