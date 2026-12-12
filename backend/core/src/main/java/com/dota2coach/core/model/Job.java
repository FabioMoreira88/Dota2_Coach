package com.dota2coach.core.model;

import com.dota2coach.core.enums.JobStatus;
import com.dota2coach.core.enums.JobType;
import com.dota2coach.core.enums.Position;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Raio-X ou análise de partida que roda em segundo plano. {@code resultId} é o id do Raio-X ou o id da partida,
 * para o front abrir o resultado.
 */
@Entity
@Table(name = "job")
public class Job {

    private static final int MAX_MESSAGE = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private JobType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private JobStatus status;

    @Column(name = "match_id")
    private Long matchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "position", length = 20)
    private Position position;

    /** Se o job chama a IA paga; conta no limite diário da conta. */
    @Column(name = "uses_ai", nullable = false)
    private boolean usesAi;

    @Column(name = "step", length = 200)
    private String step;

    @Column(name = "message", length = MAX_MESSAGE)
    private String message;

    @Column(name = "result_id")
    private Long resultId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected Job() {}

    public Job(long accountId, JobType type, Long matchId, Position position, boolean usesAi, Instant createdAt) {
        this.accountId = accountId;
        this.type = type;
        this.matchId = matchId;
        this.position = position;
        this.usesAi = usesAi;
        this.createdAt = createdAt;
        this.status = JobStatus.QUEUED;
        this.step = "Na fila";
    }

    public void start(Instant at) {
        status = JobStatus.RUNNING;
        startedAt = at;
    }

    public void step(String text) {
        step = text;
    }

    public void result(Long id) {
        resultId = id;
    }

    /** O job terminou sem chamar a IA (por exemplo, partida sem replay): não conta no limite. */
    public void skipAi() {
        usesAi = false;
    }

    public void done(String finalMessage, Instant at) {
        status = JobStatus.DONE;
        step = null;
        message = trim(finalMessage);
        finishedAt = at;
    }

    public void fail(String reason, Instant at) {
        status = JobStatus.FAILED;
        message = trim(reason);
        finishedAt = at;
    }

    private static String trim(String text) {
        return text == null || text.length() <= MAX_MESSAGE ? text : text.substring(0, MAX_MESSAGE);
    }

    public Long getId() {
        return id;
    }

    public long getAccountId() {
        return accountId;
    }

    public JobType getType() {
        return type;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Long getMatchId() {
        return matchId;
    }

    public Position getPosition() {
        return position;
    }

    public boolean isUsesAi() {
        return usesAi;
    }

    public String getStep() {
        return step;
    }

    public String getMessage() {
        return message;
    }

    public Long getResultId() {
        return resultId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }
}
