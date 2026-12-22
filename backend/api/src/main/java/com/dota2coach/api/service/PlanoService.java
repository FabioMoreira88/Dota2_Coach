package com.dota2coach.api.service;

import com.dota2coach.api.config.PlanoProperties;
import com.dota2coach.api.config.PlanoProperties.Limites;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AssinaturaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Diz em que plano cada conta está agora e o que ele libera. */
@Service
public class PlanoService {

    /** Assinaturas pagas pela Stripe; o Pro dado à mão não tem primeira semana. */
    static final String PROVEDOR_PAGO = "stripe";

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

    /**
     * A primeira semana de uma assinatura paga, enquanto ela durar: o coach libera menos e o jogador pode pedir o
     * reembolso. Vazio fora dela, no Grátis e no Pro dado à mão.
     */
    public Optional<PrimeiraSemana> primeiraSemana(long accountId) {
        Instant agora = clock.instant();
        return assinaturas.findById(accountId)
                .filter(a -> PROVEDOR_PAGO.equals(a.getProvedor()) && a.getPlano() != Plano.GRATIS)
                .filter(this::valeAgora)
                .map(a -> new PrimeiraSemana(a.getInicio(),
                        a.getInicio().plus(Duration.ofDays(properties.primeiraSemana().dias()))))
                .filter(p -> agora.isBefore(p.ate()));
    }

    /** Quanto o coach libera na primeira semana. */
    public PlanoProperties.PrimeiraSemana limitesPrimeiraSemana() {
        return properties.primeiraSemana();
    }

    /**
     * Começo e fim da primeira semana da assinatura.
     *
     * @param desde o primeiro pagamento
     * @param ate quando os limites normais voltam e o reembolso acaba
     */
    public record PrimeiraSemana(Instant desde, Instant ate) {}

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
