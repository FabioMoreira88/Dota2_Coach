package com.dota2coach.api.dto.response;

import com.dota2coach.api.service.AssinaturaService;
import com.dota2coach.core.model.Assinatura;
import java.time.Instant;

/**
 * Tela "Minha assinatura".
 *
 * @param plan plano que vale agora (GRATIS, PRO ou FUNDADOR)
 * @param status situação da assinatura paga (ATIVA, CANCELADA, PAGAMENTO_PENDENTE, ENCERRADA), ou null sem assinatura
 * @param periodicidade MENSAL ou ANUAL, ou null
 * @param fimPeriodo até quando o período pago vale; numa assinatura ativa, é a data da próxima cobrança
 * @param renovacaoAutomatica se a assinatura renova sozinha no fim do período
 * @param gerenciavel se dá para abrir o portal da Stripe (trocar cartão, ver faturas, cancelar)
 * @param cobrancaLigada se este servidor já vende o Pro
 * @param reembolsoAte até quando dá para desistir com o dinheiro de volta (7 dias do primeiro pagamento), ou null
 * @param reembolsada se a última assinatura foi cancelada com reembolso
 * @param fundadorVagasRestantes vagas com o preço de Fundador que ainda dá para assinar (0 esconde a oferta)
 */
public record AssinaturaResponse(
        String plan,
        String planName,
        String status,
        String periodicidade,
        Instant fimPeriodo,
        boolean renovacaoAutomatica,
        boolean gerenciavel,
        boolean cobrancaLigada,
        Instant reembolsoAte,
        boolean reembolsada,
        long fundadorVagasRestantes) {

    public static AssinaturaResponse of(AssinaturaService.Situacao s) {
        Assinatura a = s.assinatura();
        return new AssinaturaResponse(s.plano().name(), s.plano().nome(),
                a == null ? null : a.getStatus().name(),
                a == null ? null : a.getPeriodicidade(),
                a == null ? null : a.getFimPeriodo(),
                a != null && a.isRenovacaoAutomatica(),
                a != null && a.getClienteExterno() != null && s.cobrancaLigada(),
                s.cobrancaLigada(),
                s.reembolsoAte(),
                a != null && a.getReembolsadaEm() != null,
                s.fundadorVagasRestantes());
    }
}
