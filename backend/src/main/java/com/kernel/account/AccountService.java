package com.kernel.account;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** The rules for registering, signing in and keeping an account's details. */
@Service
public class AccountService {

    /** One message for every sign-in failure, so it never reveals whether an email is registered. */
    static final String SIGN_IN_FAILED = "Email or password is incorrect, or sign-in is temporarily unavailable.";

    private final UserAccountRepository users;
    private final RiskProfileRepository risks;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final TransactionTemplate transactions;

    /** Checked against when the email is unknown, so unknown and wrong-password take equally long. */
    private final String dummyHash;

    public AccountService(UserAccountRepository users, RiskProfileRepository risks,
                          PasswordEncoder passwords, Clock clock, TransactionTemplate transactions) {
        this.users = users;
        this.risks = risks;
        this.passwords = passwords;
        this.clock = clock;
        this.transactions = transactions;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    public static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** bcrypt only reads the first 72 bytes, so a longer password would be silently cut short. */
    public static void requireHashablePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw problem(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes.");
        }
    }

    public UserAccount register(String name, String email, String password) {
        String normalized = normalize(email);
        if (users.findByEmail(normalized).isPresent()) {
            throw problem(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        requireHashablePassword(password);
        return users.saveAndFlush(UserAccount.investor(name.strip(), normalized, passwords.encode(password)));
    }

    /**
     * Checking a password is slow on purpose, so it happens before the account is locked: many guesses at once then
     * cannot tie up the database. The decision is made after locking, one attempt at a time, on fresh values, so
     * guesses sent together are all counted and none gets through once the limit is reached.
     */
    public UserAccount login(String email, String password) {
        String normalized = normalize(email);
        String hash = users.findByEmail(normalized).map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean matched = passwords.matches(password, hash);
        // The failure is thrown out here: thrown inside, it would undo the count of wrong passwords.
        return transactions.execute(tx -> decide(normalized, matched)).orElseThrow(AccountService::signInFailed);
    }

    private Optional<UserAccount> decide(String normalizedEmail, boolean matched) {
        UserAccount account = users.findByEmailForUpdate(normalizedEmail).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        if (account == null || !account.isEnabled() || account.isLocked(now)) {
            return Optional.empty();
        }
        if (matched) {
            account.recordSuccessfulLogin();
        } else {
            account.recordFailedLogin(now);
        }
        users.save(account);
        return matched ? Optional.of(account) : Optional.empty();
    }

    public UserAccount current(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> problem(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }

    private UserAccount currentForUpdate(String email) {
        return users.findByEmailForUpdate(email)
                .orElseThrow(() -> problem(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }

    @Transactional
    public UserAccount updateProfile(String email, AccountRequests.ProfileUpdate in) {
        UserAccount account = currentForUpdate(email);
        account.updateProfile(in.name().strip(), in.experience(), in.currency());
        return users.save(account);
    }

    @Transactional
    public UserAccount updateGoals(String email, AccountRequests.GoalsUpdate in) {
        UserAccount account = currentForUpdate(email);
        account.updateGoals(in.budget(), in.targetAmount(), in.horizonMonths(), in.goal().strip());
        return users.save(account);
    }

    /** Scores a quiz attempt and stores it. Earlier attempts are kept. */
    @Transactional
    public RiskProfile recordRisk(String email, List<Integer> answers) {
        int score = RiskQuiz.score(answers);
        UserAccount account = current(email);
        int horizonYears = Math.max(1, (account.getHorizonMonths() + 11) / 12);
        return risks.save(new RiskProfile(account.getId(), score, RiskQuiz.category(score), horizonYears));
    }

    public AccountView view(UserAccount account) {
        RiskProfile latest = risks.findFirstByUserIdOrderByTakenAtDescIdDesc(account.getId()).orElse(null);
        return AccountView.of(account, latest);
    }

    public List<AccountView> everyone() {
        return users.findAll().stream().map(this::view).toList();
    }

    /** Disables or re-enables a member. Administrators, and the caller's own account, are protected. */
    @Transactional
    public UserAccount setEnabled(String callerEmail, Long id, boolean enabled) {
        UserAccount target = users.findByIdForUpdate(id)
                .orElseThrow(() -> problem(HttpStatus.NOT_FOUND, "Account not found."));
        if (target.getId().equals(current(callerEmail).getId()) || target.isAdmin()) {
            throw problem(HttpStatus.BAD_REQUEST, "Administrator accounts cannot be disabled here.");
        }
        target.setEnabled(enabled);
        return users.save(target);
    }

    static ResponseStatusException problem(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    private static ResponseStatusException signInFailed() {
        return problem(HttpStatus.UNAUTHORIZED, SIGN_IN_FAILED);
    }
}
