package com.dota2coach.api.config;

import com.dota2coach.core.enums.Plano;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * O que cada plano libera ({@code dota2coach.planos.*}). Valores que faltam no {@code application.yml} vêm dos
 * padrões do plano de lançamento.
 *
 * @param gratis limites de quem não assina
 * @param pro limites do Pro
 * @param fundador limites do Fundador (os primeiros assinantes, com preço menor)
 * @param carenciaDias quantos dias o plano continua valendo quando a cobrança da renovação falha
 */
@ConfigurationProperties(prefix = "dota2coach.planos")
public record PlanoProperties(Limites gratis, Limites pro, Limites fundador, Integer carenciaDias) {

    static final Limites PADRAO_GRATIS = new Limites(1, 0, 0.15, 5, false);
    static final Limites PADRAO_PRO = new Limites(4, 15, 1.40, 60, true);

    /**
     * Limites de um plano.
     *
     * @param diagnosticosMes quantos diagnósticos do coach no Raio-X por mês
     * @param comentariosMes quantos comentários do coach na análise de partida por mês
     * @param tetoIaUsd quanto, em dólares, a IA pode gastar com a conta por mês
     * @param raioXMes quantos Raio-X por mês, com ou sem diagnóstico
     * @param gravacao se pode conectar o app de gravação (GSI)
     */
    public record Limites(Integer diagnosticosMes, Integer comentariosMes, Double tetoIaUsd, Integer raioXMes, Boolean gravacao) {

        Limites completarCom(Limites padrao) {
            return new Limites(
                    diagnosticosMes != null && diagnosticosMes >= 0 ? diagnosticosMes : padrao.diagnosticosMes(),
                    comentariosMes != null && comentariosMes >= 0 ? comentariosMes : padrao.comentariosMes(),
                    tetoIaUsd != null && tetoIaUsd >= 0 ? tetoIaUsd : padrao.tetoIaUsd(),
                    raioXMes != null && raioXMes >= 0 ? raioXMes : padrao.raioXMes(),
                    gravacao != null ? gravacao : padrao.gravacao());
        }
    }

    public PlanoProperties {
        gratis = (gratis == null ? PADRAO_GRATIS : gratis).completarCom(PADRAO_GRATIS);
        pro = (pro == null ? PADRAO_PRO : pro).completarCom(PADRAO_PRO);
        fundador = (fundador == null ? pro : fundador).completarCom(pro);
        if (carenciaDias == null || carenciaDias < 0) {
            carenciaDias = 3;
        }
    }

    public Limites de(Plano plano) {
        return switch (plano) {
            case GRATIS -> gratis;
            case PRO -> pro;
            case FUNDADOR -> fundador;
        };
    }
}
