package com.dota2coach.core.repository;

import com.dota2coach.core.enums.StatusMensagem;
import com.dota2coach.core.model.MensagemAtendimento;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MensagemAtendimentoRepository extends JpaRepository<MensagemAtendimento, Long> {

    List<MensagemAtendimento> findTop50ByAccountIdOrderByCriadaEmDesc(long accountId);

    List<MensagemAtendimento> findTop100ByOrderByCriadaEmDesc();

    List<MensagemAtendimento> findTop100ByStatusOrderByCriadaEmAsc(StatusMensagem status);

    long countByAccountIdAndCriadaEmGreaterThanEqual(long accountId, Instant desde);

    long countByStatus(StatusMensagem status);

    long countByStatusAndCriadaEmLessThan(StatusMensagem status, Instant antes);
}
