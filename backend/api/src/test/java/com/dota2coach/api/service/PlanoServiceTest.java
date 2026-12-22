package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dota2coach.api.config.PlanoProperties;
import com.dota2coach.api.config.PlanoProperties.Limites;
import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import com.dota2coach.core.repository.AssinaturaRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Plano que vale agora, com a assinatura gravada no banco (H2 com as migrações). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class PlanoServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-12T20:00:00Z");

    @Autowired
    private AssinaturaRepository assinaturas;

    private PlanoService service;

    @BeforeEach
    void setUp() {
        service = new PlanoService(assinaturas, new PlanoProperties(null, null, null, null, null),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Assinatura salvar(Plano plano, StatusAssinatura status, Instant fim) {
        Assinatura a = new Assinatura(ACCOUNT, plano, "manual", NOW.minus(Duration.ofDays(20)), fim, true);
        a.mudarStatus(status, NOW);
        return assinaturas.save(a);
    }

    @Test
    void semAssinaturaEGratis() {
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
        assertThat(service.limites(ACCOUNT)).isEqualTo(new Limites(1, 0, 0.15, 5, false));
        assertThatThrownBy(() -> service.exigirGravacao(ACCOUNT))
                .isInstanceOf(PlanoInsuficienteException.class)
                .hasMessageContaining("Pro");
    }

    @Test
    void ativaValeAteOFimDoPeriodo() {
        salvar(Plano.PRO, StatusAssinatura.ATIVA, NOW.plusSeconds(60));
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.PRO);
        assertThat(service.limites(ACCOUNT).diagnosticosMes()).isEqualTo(4);
        service.exigirGravacao(ACCOUNT);

        salvar(Plano.PRO, StatusAssinatura.ATIVA, NOW);
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void canceladaContinuaAteOFimDoPeriodoPago() {
        salvar(Plano.FUNDADOR, StatusAssinatura.CANCELADA, NOW.plus(Duration.ofDays(5)));
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.FUNDADOR);
        assertThat(service.limites(ACCOUNT)).as("Fundador libera o mesmo que o Pro")
                .isEqualTo(new Limites(4, 15, 1.40, 60, true));
    }

    @Test
    void pagamentoPendenteTemTresDiasDeCarencia() {
        salvar(Plano.PRO, StatusAssinatura.PAGAMENTO_PENDENTE, NOW.minus(Duration.ofDays(2)));
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.PRO);

        salvar(Plano.PRO, StatusAssinatura.PAGAMENTO_PENDENTE, NOW.minus(Duration.ofDays(3)));
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void encerradaVoltaParaOGratis() {
        salvar(Plano.PRO, StatusAssinatura.ENCERRADA, null);
        assertThat(service.planoAtual(ACCOUNT)).isEqualTo(Plano.GRATIS);
    }

    @Test
    void valoresDoYmlSobrescrevemSoOQueForInformado() {
        PlanoProperties props = new PlanoProperties(new Limites(2, null, null, null, null), null, null, -1, null);
        assertThat(props.gratis()).isEqualTo(new Limites(2, 0, 0.15, 5, false));
        assertThat(props.fundador()).isEqualTo(props.pro());
        assertThat(props.carenciaDias()).isEqualTo(3);
    }
}
