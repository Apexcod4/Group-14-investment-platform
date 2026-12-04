package com.kernel.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * A person who signs in to Kernel. Maps the shared {@code users} table, so wallets, portfolios
 * and recommendations can all point at the same id.
 */
@Entity
@Table(name = "users")
public class UserAccount {

    public static final String ROLE_INVESTOR = "INVESTOR";
    public static final String ROLE_ADMIN = "ADMIN";

    static final int MAX_FAILED_LOGINS = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    private String role = ROLE_INVESTOR;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(nullable = false, length = 20)
    private String experience = "BEGINNER";

    @Column(nullable = false, length = 3)
    private String currency = "NGN";

    @Column(nullable = false)
    private BigDecimal budget = BigDecimal.ZERO;

    @Column(name = "target_amount", nullable = false)
    private BigDecimal targetAmount = BigDecimal.ZERO;

    @Column(name = "horizon_months", nullable = false)
    private int horizonMonths = 12;

    @Column(nullable = false, length = 200)
    private String goal = "Build long-term wealth";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now(ZoneOffset.UTC);

    protected UserAccount() {} // required by JPA

    private UserAccount(String name, String email, String passwordHash, String role) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /** Public registration can only ever create a member, never an administrator. */
    public static UserAccount investor(String name, String email, String passwordHash) {
        return new UserAccount(name, email, passwordHash, ROLE_INVESTOR);
    }

    public static UserAccount admin(String name, String email, String passwordHash) {
        return new UserAccount(name, email, passwordHash, ROLE_ADMIN);
    }

    public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

    public boolean isLocked(LocalDateTime now) { return lockedUntil != null && lockedUntil.isAfter(now); }

    /** Counts a wrong password and locks sign-in for a while after too many in a row. */
    public void recordFailedLogin(LocalDateTime now) {
        failedLogins++;
        if (failedLogins >= MAX_FAILED_LOGINS) {
            lockedUntil = now.plus(LOCK_TIME);
            failedLogins = 0;
        }
    }

    public void recordSuccessfulLogin() {
        failedLogins = 0;
        lockedUntil = null;
    }

    public void updateProfile(String name, String experience, String currency) {
        this.name = name;
        this.experience = experience;
        this.currency = currency;
    }

    public void updateGoals(BigDecimal budget, BigDecimal targetAmount, int horizonMonths, String goal) {
        this.budget = budget;
        this.targetAmount = targetAmount;
        this.horizonMonths = horizonMonths;
        this.goal = goal;
    }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public int getFailedLogins() { return failedLogins; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public String getExperience() { return experience; }
    public String getCurrency() { return currency; }
    public BigDecimal getBudget() { return budget; }
    public BigDecimal getTargetAmount() { return targetAmount; }
    public int getHorizonMonths() { return horizonMonths; }
    public String getGoal() { return goal; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
