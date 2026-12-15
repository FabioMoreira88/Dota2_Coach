package com.dota2coach.core.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Medalha que o app viu na conta num momento. Só é gravada quando muda, então cada linha é uma troca. */
@Entity
@Table(name = "rank_observation")
public class RankObservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private long accountId;

    @Column(name = "rank_tier", nullable = false)
    private int rankTier;

    @Column(name = "leaderboard_rank")
    private Integer leaderboardRank;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    protected RankObservation() {}

    public RankObservation(long accountId, int rankTier, Integer leaderboardRank, Instant observedAt) {
        this.accountId = accountId;
        this.rankTier = rankTier;
        this.leaderboardRank = leaderboardRank;
        this.observedAt = observedAt;
    }

    public Long getId() {
        return id;
    }

    public long getAccountId() {
        return accountId;
    }

    public int getRankTier() {
        return rankTier;
    }

    public Integer getLeaderboardRank() {
        return leaderboardRank;
    }

    public Instant getObservedAt() {
        return observedAt;
    }
}
