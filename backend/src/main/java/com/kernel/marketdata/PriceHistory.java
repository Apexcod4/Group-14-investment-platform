package com.kernel.marketdata;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/** The closing price of one asset on one trading day. */
@Entity
@Table(name = "price_history")
public class PriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    @Column(name = "close_price", nullable = false)
    private BigDecimal closePrice;

    protected PriceHistory() {} // required by JPA

    public PriceHistory(Long assetId, LocalDate priceDate, BigDecimal closePrice) {
        this.assetId = assetId;
        this.priceDate = priceDate;
        this.closePrice = closePrice;
    }

    public Long getId() { return id; }
    public Long getAssetId() { return assetId; }
    public LocalDate getPriceDate() { return priceDate; }
    public BigDecimal getClosePrice() { return closePrice; }
}
