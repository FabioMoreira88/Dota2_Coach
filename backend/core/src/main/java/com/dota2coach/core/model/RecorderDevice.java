package com.dota2coach.core.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * App de gravação instalado no computador de um jogador. O app se identifica com um token que só ele conhece;
 * o banco guarda apenas o hash.
 */
@Entity
@Table(name = "recorder_device")
public class RecorderDevice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private long accountId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    /** Último sinal do app. */
    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    /** Última vez que o app disse que o Dota estava mandando dados. */
    @Column(name = "dota_seen_at")
    private Instant dotaSeenAt;

    /** Partida que o app está gravando agora, pelo último sinal. */
    @Column(name = "recording_match_id")
    private Long recordingMatchId;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    /** Quando o app avisou que foi fechado; um sinal depois disso mostra que abriu de novo. */
    @Column(name = "closed_at")
    private Instant closedAt;

    protected RecorderDevice() {}

    public RecorderDevice(long accountId, String name, String tokenHash, Instant createdAt) {
        this.accountId = accountId;
        this.name = name;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
    }

    /** Registra um sinal do app. */
    public void signal(Instant now, boolean dotaConnected, Long recordingMatchId) {
        this.lastSeenAt = now;
        if (dotaConnected) {
            this.dotaSeenAt = now;
        }
        this.recordingMatchId = recordingMatchId;
    }

    /** O app foi fechado: nada está sendo gravado até ele abrir de novo. */
    public void close(Instant now) {
        this.lastSeenAt = now;
        this.closedAt = now;
        this.recordingMatchId = null;
    }

    /** Se o app está aberto: mandou sinal depois do último aviso de fechado. */
    public boolean isOpen() {
        return lastSeenAt != null && (closedAt == null || lastSeenAt.isAfter(closedAt));
    }

    public void touch(Instant now) {
        this.lastSeenAt = now;
    }

    public void revoke(Instant now) {
        this.revokedAt = now;
    }

    public Long getId() {
        return id;
    }

    public long getAccountId() {
        return accountId;
    }

    public String getName() {
        return name;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    public Instant getDotaSeenAt() {
        return dotaSeenAt;
    }

    public Long getRecordingMatchId() {
        return recordingMatchId;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }
}
