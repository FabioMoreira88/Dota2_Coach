package com.dota2coach.api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Regras do lançamento ({@code dota2coach.lancamento.*}).
 *
 * @param admins contas Steam (account id) que abrem a página /admin; vazio, ninguém abre
 * @param fundadorVagas quantas assinaturas com o preço de Fundador podem existir ao mesmo tempo
 */
@ConfigurationProperties(prefix = "dota2coach.lancamento")
public record LancamentoProperties(List<Long> admins, Integer fundadorVagas) {

    public LancamentoProperties {
        admins = admins == null ? List.of() : List.copyOf(admins);
        fundadorVagas = fundadorVagas == null || fundadorVagas < 0 ? 100 : fundadorVagas;
    }
}
