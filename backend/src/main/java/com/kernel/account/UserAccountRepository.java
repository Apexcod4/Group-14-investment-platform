package com.kernel.account;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Emails are stored lower-case, so look them up with {@link AccountService#normalize}. */
    Optional<UserAccount> findByEmail(String email);

    /**
     * The same account, locked until the transaction ends. Saving an account writes every column, so anything that
     * changes one must read it this way: otherwise it could save an old copy over a new lock-out or a "disable".
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.email = :email")
    Optional<UserAccount> findByEmailForUpdate(@Param("email") String email);

    /** Like {@link #findByEmailForUpdate}, by id. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserAccount u where u.id = :id")
    Optional<UserAccount> findByIdForUpdate(@Param("id") Long id);

    /** Whether this member exists and an administrator has not disabled them. */
    boolean existsByIdAndEnabledTrue(Long id);
}
