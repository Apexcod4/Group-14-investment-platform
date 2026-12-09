package com.kernel.portfolio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

/** How many units of one asset a portfolio holds, and what they cost on average. */
@Entity
@Table(name = "holdings")
public class Holding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "portfolio_id", nullable = false)
    private Long portfolioId;

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(nullable = false, precision = 19, scale = 6)
    private BigDecimal units;

    @Column(name = "average_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal averageCost;

    protected Holding() {}

    public Holding(Long portfolioId, Long assetId, BigDecimal units, BigDecimal averageCost) {
        this.portfolioId = portfolioId;
        this.assetId = assetId;
        this.units = units;
        this.averageCost = averageCost;
    }

    /** Adds a purchase and re-works the average cost (weighted by units). */
    public void add(BigDecimal boughtUnits, BigDecimal pricePaid) {
        BigDecimal total = units.add(boughtUnits);
        averageCost = units.multiply(averageCost).add(boughtUnits.multiply(pricePaid))
                .divide(total, 4, java.math.RoundingMode.HALF_UP);
        units = total;
    }

    public Long getPortfolioId() { return portfolioId; }
    public Long getAssetId() { return assetId; }
    public BigDecimal getUnits() { return units; }
    public BigDecimal getAverageCost() { return averageCost; }
}
