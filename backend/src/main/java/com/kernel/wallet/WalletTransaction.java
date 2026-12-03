package com.kernel.wallet;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "transactions")                    // Member E's table, not a new one
public class WalletTransaction {

    public static final String TYPE_CREDIT = "CREDIT";
    public static final String TYPE_DEBIT = "DEBIT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long walletId;                       // maps to wallet_id
    private Long assetId;                        // maps to asset_id (empty for wallet funding)
    private String type;                         // TYPE_CREDIT or TYPE_DEBIT

    @Column(precision = 19, scale = 4)
    private BigDecimal amount;                   // naira

    @Column(precision = 19, scale = 6)
    private BigDecimal units;                    // asset units (empty for wallet funding)

    @Column(unique = true, nullable = false)
    private String reference;

    private String status;                       // e.g. "COMPLETED"
    private LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);   // UTC, like the rest of Kernel

    public WalletTransaction() {}

    public WalletTransaction(Long walletId, String type, BigDecimal amount,
                             String reference, String status) {
        this.walletId = walletId;
        this.type = type;
        this.amount = amount;
        this.reference = reference;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getWalletId() { return walletId; }
    public Long getAssetId() { return assetId; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getUnits() { return units; }
    public String getReference() { return reference; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}