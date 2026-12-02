package com.kernel.wallet;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    // JpaRepository already gives us save(), findById(), delete() for free

    Optional<Wallet> findByUserId(Long userId);
    // Spring reads the method NAME and writes the search for us:
    // "find a wallet by its userId". Optional = "might be empty if none exists"

    @Lock(LockModeType.PESSIMISTIC_WRITE)        // lock the row while we change it
    @Query("select w from Wallet w where w.userId = :userId") // the search to run
    Optional<Wallet> findByUserIdForUpdate(@Param("userId") Long userId);
    // Same search, but locked. If two requests hit at the same moment, the second
    // waits its turn, like a cubicle door closed while someone counts money.
}