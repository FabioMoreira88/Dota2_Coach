package com.dota2coach.core.repository;

import com.dota2coach.core.model.RankObservation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RankObservationRepository extends JpaRepository<RankObservation, Long> {

    Optional<RankObservation> findTopByAccountIdOrderByObservedAtDesc(long accountId);

    List<RankObservation> findByAccountIdOrderByObservedAt(long accountId);
}
