package com.dota2coach.api.dto.response;

import com.dota2coach.api.service.AdminService;

/**
 * Números do lançamento para a página /admin.
 *
 * @param pro assinaturas Pro valendo
 * @param fundador assinaturas Fundador valendo
 * @param fundadorVagasRestantes vagas de Fundador livres
 * @param reembolsos30Dias desistências com reembolso nos últimos 30 dias
 */
public record AdminResumoResponse(long pro, long fundador, long fundadorVagasRestantes, long reembolsos30Dias) {

    public static AdminResumoResponse of(AdminService.Resumo r) {
        return new AdminResumoResponse(r.pro(), r.fundador(), r.fundadorVagasRestantes(), r.reembolsos30Dias());
    }
}
