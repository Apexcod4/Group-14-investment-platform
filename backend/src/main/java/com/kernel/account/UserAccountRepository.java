package com.kernel.account;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Emails are stored lower-case, so look them up with {@link AccountService#normalize}. */
    Optional<UserAccount> findByEmail(String email);
}
