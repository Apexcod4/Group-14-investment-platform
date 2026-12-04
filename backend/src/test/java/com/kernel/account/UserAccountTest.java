package com.kernel.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class UserAccountTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 4, 10, 0);

    private static UserAccount member() {
        return UserAccount.investor("Ada", "ada@example.com", "hash");
    }

    @Test
    void registrationCreatesAnInvestorAndAdminsComeFromTheSeederOnly() {
        assertThat(member().getRole()).isEqualTo("INVESTOR");
        assertThat(member().isAdmin()).isFalse();
        assertThat(UserAccount.admin("Boss", "boss@example.com", "hash").isAdmin()).isTrue();
    }

    @Test
    void fourFailuresDoNotLockButTheFifthDoes() {
        UserAccount a = member();
        for (int i = 0; i < 4; i++) a.recordFailedLogin(NOW);
        assertThat(a.isLocked(NOW)).isFalse();

        a.recordFailedLogin(NOW);

        assertThat(a.isLocked(NOW)).isTrue();
        assertThat(a.isLocked(NOW.plusMinutes(14))).isTrue();
        assertThat(a.isLocked(NOW.plusMinutes(16))).isFalse();
    }

    @Test
    void aSuccessfulSignInClearsTheCountAndTheLock() {
        UserAccount a = member();
        for (int i = 0; i < 5; i++) a.recordFailedLogin(NOW);

        a.recordSuccessfulLogin();

        assertThat(a.isLocked(NOW)).isFalse();
        assertThat(a.getFailedLogins()).isZero();
    }

    @Test
    void newAccountsStartWithNairaAndNoBudget() {
        UserAccount a = member();
        assertThat(a.getCurrency()).isEqualTo("NGN");
        assertThat(a.getBudget()).isEqualByComparingTo("0");
        assertThat(a.isEnabled()).isTrue();
    }
}
