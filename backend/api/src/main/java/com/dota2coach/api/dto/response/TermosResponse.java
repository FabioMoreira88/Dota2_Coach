package com.dota2coach.api.dto.response;

import com.dota2coach.core.model.AceiteTermos;
import java.time.Instant;

/**
 * Situação do aceite dos termos.
 *
 * @param versaoAtual versão atual dos termos
 * @param aceitouAtual se a conta aceitou a versão atual e confirmou os 18 anos
 * @param aceitoEm quando aceitou pela última vez, ou null
 */
public record TermosResponse(String versaoAtual, boolean aceitouAtual, Instant aceitoEm) {

    public static TermosResponse of(String versaoAtual, AceiteTermos aceite) {
        boolean atual = aceite != null && versaoAtual.equals(aceite.getVersao()) && aceite.isMaiorIdade();
        return new TermosResponse(versaoAtual, atual, aceite == null ? null : aceite.getAceitoEm());
    }
}
