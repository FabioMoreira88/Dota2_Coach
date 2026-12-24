package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dota2coach.core.enums.StatusMensagem;
import com.dota2coach.core.enums.TipoMensagem;
import com.dota2coach.core.model.MensagemAtendimento;
import com.dota2coach.core.repository.MensagemAtendimentoRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Fale conosco com o banco de verdade (H2 com as migrações). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class AtendimentoServiceTest {

    private static final long CONTA = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-24T15:00:00Z");

    @Autowired
    private MensagemAtendimentoRepository repo;

    private AtendimentoService service;
    private final List<String> avisos = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new AtendimentoService(repo, avisos::add, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void guardaAMensagemComOContextoEAAdministracaoResponde() {
        MensagemAtendimento m = service.enviar(CONTA, TipoMensagem.BUG, "  O Raio-X travou no passo 2.  ",
                "Página: /raio-x | Navegador: Firefox");

        assertThat(m.getStatus()).isEqualTo(StatusMensagem.NOVA);
        assertThat(m.getTexto()).isEqualTo("O Raio-X travou no passo 2.");
        assertThat(service.caixa().novas()).isEqualTo(1);
        assertThat(avisos).containsExactly(
                "✉️ Fale conosco (bug) da conta 34839344:\nO Raio-X travou no passo 2.\nResponda em /admin.");

        service.responder(1L, m.getId(), "Corrigido, obrigado!");
        MensagemAtendimento lida = service.minhas(CONTA).get(0);
        assertThat(lida.getStatus()).isEqualTo(StatusMensagem.RESPONDIDA);
        assertThat(lida.getResposta()).isEqualTo("Corrigido, obrigado!");
        assertThat(lida.getRespondidaEm()).isEqualTo(NOW);
        assertThat(service.caixa().novas()).isZero();

        service.mudarStatus(m.getId(), StatusMensagem.RESOLVIDA);
        assertThat(service.caixaDeEntrada(StatusMensagem.RESOLVIDA)).hasSize(1);
        assertThatThrownBy(() -> service.responder(1L, 999L, "x"))
                .isInstanceOfSatisfying(AtendimentoException.class,
                        e -> assertThat(e.reason()).isEqualTo(AtendimentoException.Reason.MESSAGE_NOT_FOUND));
    }

    @Test
    void limitaCincoPorDiaEContaAsAtrasadas() {
        for (int i = 0; i < AtendimentoService.LIMITE_DIA; i++) {
            service.enviar(CONTA, TipoMensagem.SUGESTAO, "Sugestão número " + i, null);
        }
        assertThatThrownBy(() -> service.enviar(CONTA, TipoMensagem.SUGESTAO, "Mais uma ideia", null))
                .isInstanceOfSatisfying(AtendimentoException.class,
                        e -> assertThat(e.reason()).isEqualTo(AtendimentoException.Reason.MESSAGE_LIMIT_REACHED));
        // Outra conta não é afetada.
        service.enviar(2L, TipoMensagem.ELOGIO, "Muito bom o app!", null);

        repo.save(new MensagemAtendimento(3L, TipoMensagem.RECLAMACAO, "Ninguém respondeu", null,
                NOW.minus(AtendimentoService.PRAZO).minusSeconds(60)));
        assertThat(service.caixa().atrasadas()).isEqualTo(1);
        assertThat(service.caixa().novas()).isEqualTo(7);
        // Por status, as mais antigas primeiro.
        assertThat(service.caixaDeEntrada(StatusMensagem.NOVA).get(0).getAccountId()).isEqualTo(3L);
    }
}
