package com.kernel.account;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;

/** What the API shows about an account. It never includes the password hash or lock-out details. */
public record AccountView(
        Long id,
        String name,
        String email,
        String role,
        boolean enabled,
        String experience,
        String currency,
        BigDecimal budget,
        BigDecimal targetAmount,
        int horizonMonths,
        String goal,
        String riskProfile,
        Integer riskScore,
        Instant createdAt) {

    public static AccountView of(UserAccount a, RiskProfile risk) {
        return new AccountView(a.getId(), a.getName(), a.getEmail(), a.getRole(), a.isEnabled(),
                a.getExperience(), a.getCurrency(), a.getBudget(), a.getTargetAmount(), a.getHorizonMonths(),
                a.getGoal(), risk == null ? null : risk.getCategory(), risk == null ? null : risk.getScore(),
                a.getCreatedAt().toInstant(ZoneOffset.UTC));
    }
}
