package com.dota2coach.core.repository;

import com.dota2coach.core.model.RecorderPairing;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecorderPairingRepository extends JpaRepository<RecorderPairing, String> {

    /** Pedidos com o código ainda válidos e sem conta (deve haver no máximo um). */
    List<RecorderPairing> findByCodeAndAccountIdIsNullAndExpiresAtAfter(String code, Instant now);

    boolean existsByCodeAndExpiresAtAfter(String code, Instant now);

    void deleteByExpiresAtBefore(Instant cutoff);
}
