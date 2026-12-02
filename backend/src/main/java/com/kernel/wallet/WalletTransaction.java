package com.kernel.wallet;

import jakarta.persistence.*;
import java.time.LocalDateTime;                  // a date and time type

@Entity
@Table(name = "wallet_transactions")             // another table: the "bank statement"
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;                             // ID of this statement line

    private Long walletId;                       // which wallet this line belongs to
    private String type;                         // "CREDIT" (money in) or "DEBIT" (money out)
    private long amount;                         // how much, in kobo
    private long balanceAfter;                   // what the balance was right after this

    @Column(unique = true, nullable = false)     // no two lines may share a reference
    private String reference;                    // unique code, stops the same payment counting twice

    private String description;                  // e.g. "Test-mode funding"
    private LocalDateTime createdAt = LocalDateTime.now(); // time of creation, filled automatically

    public WalletTransaction() {}                // empty constructor for the database tool

    public WalletTransaction(Long walletId, String type, long amount,
                             long balanceAfter, String reference, String description) {
        this.walletId = walletId;                // copy each value into the matching field
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.reference = reference;
        this.description = description;
    }

    public Long getId() { return id; }          // getters, so React can receive this data
    public Long getWalletId() { return walletId; }
    public String getType() { return type; }
    public long getAmount() { return amount; }
    public long getBalanceAfter() { return balanceAfter; }
    public String getReference() { return reference; }
    public String getDescription() { return description; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}