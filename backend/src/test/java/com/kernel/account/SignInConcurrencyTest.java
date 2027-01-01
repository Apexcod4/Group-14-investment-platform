package com.kernel.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.web.server.ResponseStatusException;

/** Sign-in attempts, profile saves and an administrator's "disable" can all happen at the same moment. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:sign-in-races;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@ActiveProfiles("test")
class SignInConcurrencyTest {

    private static final String PASSWORD = "a-long-password-123";

    @Autowired AccountService accounts;
    @Autowired UserAccountRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;
    @SpyBean PasswordEncoder passwords;

    private UserAccount reload(String email) {
        return users.findByEmail(email).orElseThrow();
    }

    private void assertRefused(String email, String password) {
        assertThatThrownBy(() -> accounts.login(email, password))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining(AccountService.SIGN_IN_FAILED);
    }

    /** Runs {@code sql} on the account after sign-in has read it, while its password is still being checked. */
    private void duringThePasswordCheck(String sql, String email) {
        Mockito.doAnswer(call -> {
            jdbc.update(sql, email);
            return call.callRealMethod();
        }).when(passwords).matches(ArgumentMatchers.any(), ArgumentMatchers.any());
    }

    @Test
    void wrongPasswordsSentTogetherAreAllCounted() throws Exception {
        String email = "burst@example.com";
        accounts.register("Burst", email, PASSWORD);
        try (ExecutorService pool = Executors.newFixedThreadPool(5)) {
            List<Future<?>> guesses = new ArrayList<>();
            for (int i = 0; i < UserAccount.MAX_FAILED_LOGINS; i++) {
                guesses.add(pool.submit(() -> assertRefused(email, "wrong-password")));
            }
            for (Future<?> guess : guesses) guess.get(60, TimeUnit.SECONDS);
        }
        assertThat(reload(email).isLocked(LocalDateTime.now(clock))).isTrue();
        assertRefused(email, PASSWORD);
    }

    @Test
    void savingAProfileDoesNotWipeTheCountOfWrongPasswords() throws Exception {
        String email = "saver@example.com";
        accounts.register("Saver", email, PASSWORD);
        var update = new AccountRequests.ProfileUpdate("Saver", "BEGINNER", "USD");
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Future<?>> work = new ArrayList<>();
            for (int worker = 0; worker < 3; worker++) {
                work.add(pool.submit(() -> {
                    for (int i = 0; i < 300; i++) {
                        accounts.updateProfile(email, new AccountRequests.ProfileUpdate("Saver " + i, "BEGINNER", "NGN"));
                    }
                }));
            }
            work.add(pool.submit(() -> {
                for (int i = 0; i < UserAccount.MAX_FAILED_LOGINS; i++) assertRefused(email, "wrong-password");
            }));
            for (Future<?> f : work) f.get(60, TimeUnit.SECONDS);
        }
        accounts.updateProfile(email, update);
        assertThat(reload(email).isLocked(LocalDateTime.now(clock))).isTrue();
        assertThat(reload(email).getCurrency()).isEqualTo("USD");
    }

    @Test
    void aLockThatLandsDuringThePasswordCheckStillRefusesTheRightPassword() {
        String email = "late-lock@example.com";
        accounts.register("Late", email, PASSWORD);
        duringThePasswordCheck("update users set locked_until = timestamp '2999-01-01 00:00:00' where email = ?", email);
        assertRefused(email, PASSWORD);
        assertThat(reload(email).getLockedUntil()).isNotNull();
    }

    @Test
    void signingInCannotUndoADisableThatLandsAtTheSameMoment() {
        String email = "late-disable@example.com";
        accounts.register("Late", email, PASSWORD);
        duringThePasswordCheck("update users set enabled = false where email = ?", email);
        assertRefused(email, PASSWORD);
        assertThat(reload(email).isEnabled()).isFalse();
    }
}
