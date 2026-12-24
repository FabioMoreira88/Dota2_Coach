package com.dota2coach.api.dto.response;

import com.dota2coach.core.model.MensagemAtendimento;
import java.time.Instant;

/**
 * Mensagem do Fale conosco.
 *
 * @param accountId conta de quem mandou (só a administração vê de outras contas)
 * @param contexto página e navegador anexados pelo site
 */
public record MensagemResponse(long id, long accountId, String tipo, String texto, String contexto, String status,
        Instant criadaEm, String resposta, Instant respondidaEm) {

    public static MensagemResponse of(MensagemAtendimento m) {
        return new MensagemResponse(m.getId(), m.getAccountId(), m.getTipo().name(), m.getTexto(), m.getContexto(),
                m.getStatus().name(), m.getCriadaEm(), m.getResposta(), m.getRespondidaEm());
    }
}
