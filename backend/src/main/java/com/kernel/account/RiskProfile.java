package com.kernel.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** One completed risk quiz. Every attempt is kept, and the newest one is the user's current profile. */
@Entity
@Table(name = "risk_profiles")
public class RiskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false, length = 20)
    private String category;

    @Column(name = "horizon_years", nullable = false)
    private int horizonYears;

    @Column(name = "taken_at", nullable = false)
    private LocalDateTime takenAt = LocalDateTime.now(ZoneOffset.UTC);

    protected RiskProfile() {} // required by JPA

    public RiskProfile(Long userId, int score, String category, int horizonYears) {
        this.userId = userId;
        this.score = score;
        this.category = category;
        this.horizonYears = horizonYears;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public int getScore() { return score; }
    public String getCategory() { return category; }
    public int getHorizonYears() { return horizonYears; }
    public LocalDateTime getTakenAt() { return takenAt; }
}
