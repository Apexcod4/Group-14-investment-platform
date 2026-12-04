package com.kernel.portfolio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** A member's portfolio. {@code targetWeights} is JSON text like {"GTCO":0.2,...}, used later for rebalancing and plan runs. */
@Entity
@Table(name = "portfolios")
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "target_weights")
    private String targetWeights;

    @Column(name = "rebalance_threshold", nullable = false, precision = 9, scale = 4)
    private BigDecimal rebalanceThreshold = new BigDecimal("0.05");

    protected Portfolio() {}

    public Portfolio(Long userId, String name, String targetWeights) {
        this.userId = userId;
        this.name = name;
        this.targetWeights = targetWeights;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getTargetWeights() { return targetWeights; }
    public BigDecimal getRebalanceThreshold() { return rebalanceThreshold; }
}
