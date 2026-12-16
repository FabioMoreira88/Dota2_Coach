package com.dota2coach.core.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Pedido de pareamento do app de gravação: o app mostra o código, o jogador digita no site logado e o app busca
 * o token uma única vez pelo id do pedido (que só o app conhece).
 */
@Entity
@Table(name = "recorder_pairing")
public class RecorderPairing {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "code", nullable = false, length = 6)
    private String code;

    @Column(name = "device_name", nullable = false, length = 100)
    private String deviceName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /** Conta que confirmou o código no site; null enquanto ninguém confirmou. */
    @Column(name = "account_id")
    private Long accountId;

    /** Se o app já buscou o token: o token sai uma vez só. */
    @Column(name = "claimed", nullable = false)
    private boolean claimed;

    protected RecorderPairing() {}

    public RecorderPairing(String id, String code, String deviceName, Instant createdAt, Instant expiresAt) {
        this.id = id;
        this.code = code;
        this.deviceName = deviceName;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public void confirm(long accountId) {
        this.accountId = accountId;
    }

    public void claim() {
        this.claimed = true;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Long getAccountId() {
        return accountId;
    }

    public boolean isClaimed() {
        return claimed;
    }
}
