package com.kernel.portfolio;

import com.kernel.common.Formatting;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * How one holding is doing: value, gain and dividend figures. Pure maths with no database, so the
 * portfolio view and the dividend report can share it. Every date-based figure takes today's date as an
 * argument so tests do not depend on the clock.
 *
 * @param amountInvested     naira paid in total
 * @param units              units held
 * @param price              current price of one unit
 * @param dividendsReceived  naira of dividends paid so far
 * @param boughtOn           date of the first purchase
 * @param incomeRatePercent  the asset's stated income, percent per year
 */
public record HoldingPerformance(BigDecimal amountInvested, BigDecimal units, BigDecimal price,
                                 BigDecimal dividendsReceived, LocalDate boughtOn,
                                 BigDecimal incomeRatePercent) {

    /** Annual yield is not shown before this many days: a yearly figure from a few days is misleading. */
    public static final long MIN_DAYS_FOR_YIELD = 30;

    public BigDecimal currentValue() {
        return units.multiply(price).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal gain() {
        return currentValue().subtract(amountInvested);
    }

    public BigDecimal gainPercent() {
        return Formatting.percent(gain(), amountInvested);
    }

    public long daysHeld(LocalDate today) {
        return Math.max(1, ChronoUnit.DAYS.between(boughtOn, today));
    }

    /** What the asset should have paid so far, from its stated yearly rate. */
    public BigDecimal expectedIncomeToDate(LocalDate today) {
        return amountInvested.multiply(incomeRatePercent)
                .multiply(BigDecimal.valueOf(daysHeld(today)))
                .divide(BigDecimal.valueOf(36500), 2, RoundingMode.HALF_UP);
    }

    /** Dividends received as a percentage of the amount invested, scaled up to a full year. */
    public BigDecimal annualisedYield(LocalDate today) {
        BigDecimal perYear = dividendsReceived.multiply(BigDecimal.valueOf(365))
                .divide(BigDecimal.valueOf(daysHeld(today)), 6, RoundingMode.HALF_UP);
        return Formatting.percent(perYear, amountInvested);
    }

    /** True once the holding is old enough for {@link #annualisedYield} to mean something. */
    public boolean yieldIsMeaningful(LocalDate today) {
        return daysHeld(today) >= MIN_DAYS_FOR_YIELD;
    }

    /** Price gain plus dividends, as a percentage of the amount invested. */
    public BigDecimal totalReturnPercent() {
        return Formatting.percent(gain().add(dividendsReceived), amountInvested);
    }
}
