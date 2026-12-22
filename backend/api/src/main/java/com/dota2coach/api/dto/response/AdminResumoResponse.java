package com.dota2coach.api.dto.response;

import com.dota2coach.api.service.AdminService;
import java.util.Map;

/**
 * Números do lançamento para a página /admin.
 *
 * @param pro assinaturas Pro valendo
 * @param fundador assinaturas Fundador valendo
 * @param fundadorVagasRestantes vagas de Fundador livres
 * @param reembolsos30Dias desistências com reembolso nos últimos 30 dias
 * @param porOrigem assinaturas pagas valendo por link de indicação ou campanha ("direto" sem código)
 */
public record AdminResumoResponse(long pro, long fundador, long fundadorVagasRestantes, long reembolsos30Dias,
        Map<String, Long> porOrigem) {

    public static AdminResumoResponse of(AdminService.Resumo r) {
        return new AdminResumoResponse(r.pro(), r.fundador(), r.fundadorVagasRestantes(), r.reembolsos30Dias(), r.porOrigem());
    }
}
