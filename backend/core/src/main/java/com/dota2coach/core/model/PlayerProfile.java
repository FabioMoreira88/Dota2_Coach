package com.dota2coach.core.model;

import com.dota2coach.core.enums.Position;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** O que o jogador informou sobre si no app. A posição principal é sempre a que ele escolheu. */
@Entity
@Table(name = "player_profile")
public class PlayerProfile {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "position", length = 20)
    private Position position;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlayerProfile() {}

    public PlayerProfile(long accountId, Position position, Instant updatedAt) {
        this.accountId = accountId;
        this.position = position;
        this.updatedAt = updatedAt;
    }

    public long getAccountId() {
        return accountId;
    }

    public Position getPosition() {
        return position;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void changePosition(Position newPosition, Instant at) {
        this.position = newPosition;
        this.updatedAt = at;
    }
}
