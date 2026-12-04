package com.kernel.account;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Request bodies for the account endpoints, with their validation rules. */
public final class AccountRequests {

    private AccountRequests() {}

    // The toString of anything that holds a password hides it, so it can never reach a log by accident.
    public record Registration(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) {
        @Override public String toString() { return "Registration[redacted]"; }
    }

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "Login[redacted]"; }
    }

    public record ProfileUpdate(
            @NotBlank @Size(max = 100) String name,
            @NotNull @Pattern(regexp = "BEGINNER|INTERMEDIATE|EXPERIENCED") String experience,
            @NotNull @Pattern(regexp = "USD|NGN|GBP|EUR") String currency) {}

    public record GoalsUpdate(
            @NotNull @DecimalMin("0.01") @DecimalMax("999999999999.99") @Digits(integer = 12, fraction = 2) BigDecimal budget,
            @NotNull @DecimalMin("0.01") @DecimalMax("999999999999.99") @Digits(integer = 12, fraction = 2) BigDecimal targetAmount,
            @NotNull @Min(1) @Max(600) Integer horizonMonths,
            @NotBlank @Size(max = 200) String goal) {}

    public record RiskAnswers(
            @NotNull @Size(min = 5, max = 5) List<@NotNull @Min(0) @Max(3) Integer> answers) {}

    public record StatusChange(@NotNull Boolean enabled) {}

    public record LessonInput(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 60) String category,
            @NotBlank @Size(max = 500) String summary,
            @NotBlank @Size(max = 12000) String content,
            @Min(1) @Max(120) int minutes,
            boolean published) {}
}
