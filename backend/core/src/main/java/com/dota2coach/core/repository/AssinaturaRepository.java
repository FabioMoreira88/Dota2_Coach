package com.dota2coach.core.repository;

import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

    Optional<Assinatura> findByIdExterno(String idExterno);

    long countByPlanoAndProvedorAndStatusNot(Plano plano, String provedor, StatusAssinatura status);

    long countByPlanoAndStatusIn(Plano plano, Collection<StatusAssinatura> status);

    long countByReembolsadaEmGreaterThanEqual(Instant desde);
}
