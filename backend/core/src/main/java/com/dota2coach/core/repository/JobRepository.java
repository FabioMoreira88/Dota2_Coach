package com.dota2coach.core.repository;

import com.dota2coach.core.enums.JobStatus;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.model.Job;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<Job, Long> {

    Optional<Job> findByIdAndAccountId(long id, long accountId);

    List<Job> findTop10ByAccountIdOrderByCreatedAtDesc(long accountId);

    boolean existsByAccountIdAndStatusIn(long accountId, Collection<JobStatus> statuses);

    long countByAccountIdAndUsesAiTrueAndStatusNotAndCreatedAtGreaterThanEqual(long accountId, JobStatus status,
            Instant since);

    long countByAccountIdAndTypeAndStatusNotAndCreatedAtGreaterThanEqual(long accountId, JobType type,
            JobStatus status, Instant since);

    long countByAccountIdAndTypeAndUsesAiTrueAndStatusNotAndCreatedAtGreaterThanEqual(long accountId, JobType type,
            JobStatus status, Instant since);

    long countByUsesAiTrueAndStatusNotAndCreatedAtGreaterThanEqual(JobStatus status, Instant since);

    List<Job> findByStatusIn(Collection<JobStatus> statuses);
}
