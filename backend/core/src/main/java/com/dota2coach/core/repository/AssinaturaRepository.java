package com.dota2coach.core.repository;

import com.dota2coach.core.model.Assinatura;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

    Optional<Assinatura> findByIdExterno(String idExterno);
}
