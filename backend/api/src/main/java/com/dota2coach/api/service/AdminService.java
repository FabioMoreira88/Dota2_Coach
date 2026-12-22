package com.dota2coach.api.service;

import com.dota2coach.api.config.LancamentoProperties;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AssinaturaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Página /admin: dar ou tirar um plano à mão e ver como vão as assinaturas. Só as contas listadas entram. */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);
    private static final EnumSet<StatusAssinatura> VALENDO =
            EnumSet.of(StatusAssinatura.ATIVA, StatusAssinatura.CANCELADA, StatusAssinatura.PAGAMENTO_PENDENTE);

    /**
     * Números do lançamento.
     *
     * @param pro assinaturas Pro valendo (pagas ou dadas à mão)
     * @param fundador assinaturas Fundador valendo
     * @param fundadorVagasRestantes vagas de Fundador que ainda dá para vender
     * @param reembolsos30Dias quantas desistências com reembolso nos últimos 30 dias
     * @param porOrigem assinaturas pagas valendo por link de indicação ou campanha ("direto" sem código)
     */
    public record Resumo(long pro, long fundador, long fundadorVagasRestantes, long reembolsos30Dias,
            Map<String, Long> porOrigem) {}

    private final AssinaturaRepository assinaturas;
    private final AssinaturaService cobranca;
    private final LancamentoProperties properties;
    private final Clock clock;

    public AdminService(AssinaturaRepository assinaturas, AssinaturaService cobranca,
            LancamentoProperties properties, Clock clock) {
        this.assinaturas = assinaturas;
        this.cobranca = cobranca;
        this.properties = properties;
        this.clock = clock;
    }

    public boolean admin(long accountId) {
        return properties.admins().contains(accountId);
    }

    public void exigirAdmin(long accountId) {
        if (!admin(accountId)) {
            throw new AdminException(AdminException.Reason.ADMIN_ONLY, "Página só para a administração.");
        }
    }

    public Resumo resumo() {
        return new Resumo(assinaturas.countByPlanoAndStatusIn(Plano.PRO, VALENDO),
                assinaturas.countByPlanoAndStatusIn(Plano.FUNDADOR, VALENDO), cobranca.fundadorVagasRestantes(),
                assinaturas.countByReembolsadaEmGreaterThanEqual(clock.instant().minus(Duration.ofDays(30))),
                porOrigem());
    }

    private Map<String, Long> porOrigem() {
        Map<String, Long> mapa = new LinkedHashMap<>();
        assinaturas.contarPorOrigem(AssinaturaService.PROVEDOR, VALENDO)
                .forEach(o -> mapa.merge(o.getOrigem() == null ? "direto" : o.getOrigem(), o.getTotal(), Long::sum));
        return mapa;
    }

    public AssinaturaService.Situacao situacao(long accountId) {
        return cobranca.situacao(accountId);
    }

    /**
     * Dá um plano à mão por alguns dias. Não mexe em quem paga pela Stripe, para não perder a cobrança dele.
     *
     * @param admin quem deu, para o log
     */
    @Transactional
    public AssinaturaService.Situacao conceder(long admin, long accountId, Plano plano, int dias) {
        if (plano == Plano.GRATIS || dias < 1 || dias > 400) {
            throw new AdminException(AdminException.Reason.INVALID_GRANT,
                    "Escolha Pro ou Fundador e de 1 a 400 dias.");
        }
        Instant agora = clock.instant();
        Optional<Assinatura> atual = assinaturas.findById(accountId);
        if (atual.filter(a -> AssinaturaService.PROVEDOR.equals(a.getProvedor()) && VALENDO.contains(a.getStatus()))
                .isPresent()) {
            throw new AdminException(AdminException.Reason.PAID_SUBSCRIPTION,
                    "Essa conta paga pela Stripe. Para compensar, use um cupom ou o painel da Stripe.");
        }
        Instant fim = agora.plus(Duration.ofDays(dias));
        Assinatura a = atual.orElseGet(() -> new Assinatura(accountId, plano, "manual", agora, fim, false));
        a.concederManual(plano, fim, agora);
        assinaturas.save(a);
        log.info("Admin {}: deu {} por {} dia(s) à conta {}.", admin, plano, dias, accountId);
        return cobranca.situacao(accountId);
    }

    /** Tira o plano dado à mão. O pago pela Stripe só se cancela pelo portal ou pela Stripe. */
    @Transactional
    public AssinaturaService.Situacao revogar(long admin, long accountId) {
        Assinatura a = assinaturas.findById(accountId).filter(x -> "manual".equals(x.getProvedor()))
                .orElseThrow(() -> new AdminException(AdminException.Reason.INVALID_GRANT,
                        "Essa conta não tem plano dado à mão."));
        a.mudarStatus(StatusAssinatura.ENCERRADA, clock.instant());
        assinaturas.save(a);
        log.info("Admin {}: tirou o plano manual da conta {}.", admin, accountId);
        return cobranca.situacao(accountId);
    }
}
