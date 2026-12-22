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
 * @param primeiraSemana limite menor nos primeiros dias de uma assinatura paga, enquanto vale o reembolso
 */
@ConfigurationProperties(prefix = "dota2coach.planos")
public record PlanoProperties(Limites gratis, Limites pro, Limites fundador, Integer carenciaDias,
        PrimeiraSemana primeiraSemana) {

    /**
     * Nos primeiros dias da assinatura paga o jogador pode desistir e receber tudo de volta (CDC, art. 49). Nesses
     * dias o coach libera menos, para quem assina, usa tudo e pede o dinheiro de volta não custar caro.
     *
     * @param dias quantos dias, a partir do primeiro pagamento (o reembolso vale nos mesmos dias)
     * @param diagnosticos quantos diagnósticos do coach nesses dias
     * @param comentarios quantos comentários de partida nesses dias
     */
    public record PrimeiraSemana(Integer dias, Integer diagnosticos, Integer comentarios) {

        public PrimeiraSemana {
            dias = dias == null || dias < 0 ? 7 : dias;
            diagnosticos = diagnosticos == null || diagnosticos < 0 ? 1 : diagnosticos;
            comentarios = comentarios == null || comentarios < 0 ? 4 : comentarios;
        }
    }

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
        if (primeiraSemana == null) {
            primeiraSemana = new PrimeiraSemana(null, null, null);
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
