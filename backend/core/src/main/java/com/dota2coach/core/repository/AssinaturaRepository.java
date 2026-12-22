package com.dota2coach.core.repository;

import com.dota2coach.core.enums.Plano;
import com.dota2coach.core.enums.StatusAssinatura;
import com.dota2coach.core.model.Assinatura;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

    Optional<Assinatura> findByIdExterno(String idExterno);

    long countByPlanoAndProvedorAndStatusNot(Plano plano, String provedor, StatusAssinatura status);

    long countByPlanoAndStatusIn(Plano plano, Collection<StatusAssinatura> status);

    long countByReembolsadaEmGreaterThanEqual(Instant desde);

    /** Assinaturas pagas valendo por origem (link de indicação ou campanha); a origem vazia é "direto". */
    @Query("select a.origem as origem, count(a) as total from Assinatura a where a.provedor = :provedor"
            + " and a.status in :status group by a.origem order by count(a) desc")
    List<PorOrigem> contarPorOrigem(@Param("provedor") String provedor,
            @Param("status") Collection<StatusAssinatura> status);

    interface PorOrigem {
        String getOrigem();

        long getTotal();
    }
}
