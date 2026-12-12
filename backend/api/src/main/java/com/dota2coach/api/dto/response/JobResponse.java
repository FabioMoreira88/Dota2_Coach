package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.JobStatus;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.Job;
import java.time.Instant;

/**
 * Andamento de um job. {@code resultId} é o id do Raio-X (RAIO_X) ou da partida (PARTIDA) assim que fica salvo;
 * {@code message} explica o resultado ou a falha.
 */
public record JobResponse(
        long id,
        JobType type,
        JobStatus status,
        Long matchId,
        Position position,
        boolean usesAi,
        String step,
        String message,
        Long resultId,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt) {

    public static JobResponse of(Job j) {
        return new JobResponse(j.getId(), j.getType(), j.getStatus(), j.getMatchId(), j.getPosition(), j.isUsesAi(),
                j.getStep(), j.getMessage(), j.getResultId(), j.getCreatedAt(), j.getStartedAt(), j.getFinishedAt());
    }
}
