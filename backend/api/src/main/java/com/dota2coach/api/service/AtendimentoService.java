package com.dota2coach.api.service;

import com.dota2coach.core.enums.StatusMensagem;
import com.dota2coach.core.enums.TipoMensagem;
import com.dota2coach.core.model.MensagemAtendimento;
import com.dota2coach.core.repository.MensagemAtendimentoRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fale conosco. A lei do comércio eletrônico (Decreto 7.962/2013, art. 4º) pede atendimento online e resposta em até
 * 5 dias; a página /admin mostra as mensagens novas e as que passaram desse prazo.
 */
@Service
public class AtendimentoService {

    /** Mensagens por conta em 24 horas. */
    static final int LIMITE_DIA = 5;
    /** Prazo de resposta. */
    public static final Duration PRAZO = Duration.ofDays(5);

    private static final Map<TipoMensagem, String> ROTULOS = Map.of(TipoMensagem.ELOGIO, "elogio",
            TipoMensagem.RECLAMACAO, "reclamação", TipoMensagem.SUGESTAO, "sugestão", TipoMensagem.BUG, "bug");

    private static final Logger log = LoggerFactory.getLogger(AtendimentoService.class);

    /**
     * Números da caixa de entrada.
     *
     * @param novas mensagens sem resposta
     * @param atrasadas mensagens sem resposta há mais de 5 dias
     */
    public record Caixa(long novas, long atrasadas) {}

    private final MensagemAtendimentoRepository mensagens;
    private final Avisos avisos;
    private final Clock clock;

    public AtendimentoService(MensagemAtendimentoRepository mensagens, Avisos avisos, Clock clock) {
        this.mensagens = mensagens;
        this.avisos = avisos;
        this.clock = clock;
    }

    /**
     * Guarda a mensagem do jogador.
     *
     * @param contexto página e navegador, anexados pelo site; cortado em 500 caracteres
     */
    @Transactional
    public MensagemAtendimento enviar(long accountId, TipoMensagem tipo, String texto, String contexto) {
        Instant agora = clock.instant();
        if (mensagens.countByAccountIdAndCriadaEmGreaterThanEqual(accountId, agora.minus(Duration.ofDays(1)))
                >= LIMITE_DIA) {
            throw new AtendimentoException(AtendimentoException.Reason.MESSAGE_LIMIT_REACHED,
                    "Você já mandou " + LIMITE_DIA + " mensagens hoje. Espere a resposta ou tente amanhã.");
        }
        String ctx = contexto == null || contexto.isBlank() ? null
                : contexto.strip().substring(0, Math.min(500, contexto.strip().length()));
        MensagemAtendimento m = mensagens.save(new MensagemAtendimento(accountId, tipo, texto.strip(), ctx, agora));
        log.info("Atendimento: mensagem {} ({}) da conta {}.", m.getId(), tipo, accountId);
        String trecho = m.getTexto().length() > 300 ? m.getTexto().substring(0, 300) + "…" : m.getTexto();
        avisos.enviar("✉️ Fale conosco (" + ROTULOS.get(tipo) + ") da conta " + accountId + ":\n" + trecho
                + "\nResponda em /admin.");
        return m;
    }

    public List<MensagemAtendimento> minhas(long accountId) {
        return mensagens.findTop50ByAccountIdOrderByCriadaEmDesc(accountId);
    }

    /** Caixa de entrada da administração: só um status (das mais antigas para as novas) ou as últimas 100. */
    public List<MensagemAtendimento> caixaDeEntrada(StatusMensagem status) {
        return status == null ? mensagens.findTop100ByOrderByCriadaEmDesc()
                : mensagens.findTop100ByStatusOrderByCriadaEmAsc(status);
    }

    public Caixa caixa() {
        return new Caixa(mensagens.countByStatus(StatusMensagem.NOVA),
                mensagens.countByStatusAndCriadaEmLessThan(StatusMensagem.NOVA, clock.instant().minus(PRAZO)));
    }

    @Transactional
    public MensagemAtendimento responder(long admin, long id, String texto) {
        MensagemAtendimento m = buscar(id);
        m.responder(texto.strip(), clock.instant());
        log.info("Atendimento: admin {} respondeu a mensagem {}.", admin, id);
        return mensagens.save(m);
    }

    @Transactional
    public MensagemAtendimento mudarStatus(long id, StatusMensagem status) {
        MensagemAtendimento m = buscar(id);
        m.mudarStatus(status);
        return mensagens.save(m);
    }

    private MensagemAtendimento buscar(long id) {
        return mensagens.findById(id).orElseThrow(() -> new AtendimentoException(
                AtendimentoException.Reason.MESSAGE_NOT_FOUND, "Mensagem não encontrada."));
    }
}
