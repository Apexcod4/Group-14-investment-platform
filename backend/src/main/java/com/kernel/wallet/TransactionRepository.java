package com.kernel.wallet;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<WalletTransaction, Long> {

    Optional<WalletTransaction> findByReference(String reference);
    // find a statement line by its unique reference (used to spot duplicates)

    List<WalletTransaction> findByWalletIdOrderByCreatedAtDesc(Long walletId);
    // all lines for one wallet, newest first
}