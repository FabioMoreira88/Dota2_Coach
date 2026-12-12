package com.dota2coach.core.repository;

import com.dota2coach.core.model.CoachDiagnosis;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoachDiagnosisRepository extends JpaRepository<CoachDiagnosis, Long> {

    List<CoachDiagnosis> findByReportIdOrderByGeneratedAtDesc(long reportId);

    /** Diagnóstico mais recente da conta, já com o Raio-X a que ele pertence. */
    @EntityGraph(attributePaths = "report")
    Optional<CoachDiagnosis> findFirstByReportAccountIdOrderByGeneratedAtDesc(long accountId);
}
