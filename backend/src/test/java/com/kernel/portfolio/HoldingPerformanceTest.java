package com.kernel.portfolio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class HoldingPerformanceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    /** NGN 10,000 put in on 1 Oct 2026, 40 units now worth 260, paying 5% a year, NGN 150 of dividends so far. */
    private final HoldingPerformance holding = new HoldingPerformance(
            new BigDecimal("10000"), new BigDecimal("40"), new BigDecimal("260"),
            new BigDecimal("150"), LocalDate.of(2026, 10, 1), new BigDecimal("5"));

    @Test
    void valueGainAndGainPercent() {
        assertThat(holding.currentValue()).isEqualByComparingTo("10400.00");
        assertThat(holding.gain()).isEqualByComparingTo("400.00");
        assertThat(holding.gainPercent()).isEqualByComparingTo("4.00");
    }

    @Test
    void daysHeldCountsFromThePurchaseDate() {
        assertThat(holding.daysHeld(TODAY)).isEqualTo(63);
    }

    @Test
    void daysHeldIsAtLeastOneOnTheDayOfPurchase() {
        assertThat(holding.daysHeld(LocalDate.of(2026, 10, 1))).isEqualTo(1);
    }

    @Test
    void expectedIncomeFollowsTheStatedYearlyRate() {
        // 10,000 x 5% x 63 / 365 = 86.30
        assertThat(holding.expectedIncomeToDate(TODAY)).isEqualByComparingTo("86.30");
    }

    @Test
    void annualisedYieldScalesDividendsToAYear() {
        // 150 x 365 / 63 = 869.05 a year, which is 8.69% of 10,000
        assertThat(holding.annualisedYield(TODAY)).isEqualByComparingTo("8.69");
    }

    @Test
    void yieldOnlyMeansSomethingAfterThirtyDays() {
        assertThat(holding.yieldIsMeaningful(LocalDate.of(2026, 10, 20))).isFalse();
        assertThat(holding.yieldIsMeaningful(LocalDate.of(2026, 10, 31))).isTrue();
    }

    @Test
    void totalReturnAddsDividendsToThePriceGain() {
        // (400 + 150) / 10,000 = 5.50%
        assertThat(holding.totalReturnPercent()).isEqualByComparingTo("5.50");
    }
}
