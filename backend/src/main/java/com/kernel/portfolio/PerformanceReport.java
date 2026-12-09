package com.kernel.portfolio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The Kernel results report: gain or loss, percentage return, Sharpe ratio and how concentrated the portfolio is.
 *
 * <p>Sharpe ratio is (return - risk-free rate) / volatility. Both rates are given in percent, and dividing
 * percent by percent gives the same answer as dividing the fractions, so no conversion is needed.
 */
public record PerformanceReport(BigDecimal gain, BigDecimal percentageReturn, BigDecimal sharpeRatio,
                                BigDecimal concentrationPercent, Status status, Concentration concentration) {

    public enum Status { PROFIT, LOSS, NO_GAIN_OR_LOSS }

    /** HIGH above 50% in one asset, MODERATE above 25%, otherwise GOOD. */
    public enum Concentration { HIGH, MODERATE, GOOD }

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /**
     * @param investmentCost       what was paid, naira
     * @param currentValue         what it is worth now, naira (include dividends if they should count)
     * @param assetValue           value of the biggest single asset, naira
     * @param totalPortfolioValue  value of the whole portfolio, naira
     * @param riskFreeRatePercent  benchmark return with no risk, percent
     * @param volatilityPercent    portfolio volatility, percent
     * @throws IllegalArgumentException when an input cannot be right
     */
    public static PerformanceReport calculate(BigDecimal investmentCost, BigDecimal currentValue,
                                              BigDecimal assetValue, BigDecimal totalPortfolioValue,
                                              BigDecimal riskFreeRatePercent, BigDecimal volatilityPercent) {
        if (investmentCost.signum() <= 0 || totalPortfolioValue.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Investment cost and total portfolio value must be greater than zero.");
        }
        if (assetValue.signum() < 0 || currentValue.signum() < 0) {
            throw new IllegalArgumentException("Values cannot be negative.");
        }
        if (assetValue.compareTo(totalPortfolioValue) > 0) {
            throw new IllegalArgumentException("Asset value cannot exceed total portfolio value.");
        }
        if (volatilityPercent.signum() <= 0) {
            throw new IllegalArgumentException("Volatility must be greater than zero.");
        }

        BigDecimal gain = currentValue.subtract(investmentCost);
        BigDecimal percentageReturn = gain.multiply(HUNDRED).divide(investmentCost, 2, RoundingMode.HALF_UP);
        BigDecimal sharpe = percentageReturn.subtract(riskFreeRatePercent)
                .divide(volatilityPercent, 2, RoundingMode.HALF_UP);
        BigDecimal concentrationPercent = assetValue.multiply(HUNDRED)
                .divide(totalPortfolioValue, 2, RoundingMode.HALF_UP);

        return new PerformanceReport(gain, percentageReturn, sharpe, concentrationPercent,
                statusOf(gain), concentrationOf(concentrationPercent));
    }

    public static Status statusOf(BigDecimal gain) {
        return gain.signum() > 0 ? Status.PROFIT : gain.signum() < 0 ? Status.LOSS : Status.NO_GAIN_OR_LOSS;
    }

    public static Concentration concentrationOf(BigDecimal concentrationPercent) {
        return concentrationPercent.compareTo(BigDecimal.valueOf(50)) > 0 ? Concentration.HIGH
                : concentrationPercent.compareTo(BigDecimal.valueOf(25)) > 0 ? Concentration.MODERATE
                : Concentration.GOOD;
    }
}
