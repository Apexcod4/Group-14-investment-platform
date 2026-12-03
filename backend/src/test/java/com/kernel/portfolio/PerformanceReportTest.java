package com.kernel.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PerformanceReportTest {

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    @Test
    void worksOutGainReturnSharpeAndConcentration() {
        PerformanceReport r = PerformanceReport.calculate(n("100000"), n("115000"), n("40000"), n("150000"),
                n("18"), n("10"));

        assertThat(r.gain()).isEqualByComparingTo("15000");
        assertThat(r.percentageReturn()).isEqualByComparingTo("15.00");
        assertThat(r.sharpeRatio()).isEqualByComparingTo("-0.30");      // (15 - 18) / 10
        assertThat(r.concentrationPercent()).isEqualByComparingTo("26.67");
        assertThat(r.status()).isEqualTo(PerformanceReport.Status.PROFIT);
        assertThat(r.concentration()).isEqualTo(PerformanceReport.Concentration.MODERATE);
    }

    @Test
    void aLossIsALoss() {
        PerformanceReport r = PerformanceReport.calculate(n("100000"), n("90000"), n("10000"), n("100000"),
                n("5"), n("10"));

        assertThat(r.status()).isEqualTo(PerformanceReport.Status.LOSS);
        assertThat(r.percentageReturn()).isEqualByComparingTo("-10.00");
        assertThat(r.concentration()).isEqualTo(PerformanceReport.Concentration.GOOD);
    }

    @Test
    void noGainIsNoGain() {
        PerformanceReport r = PerformanceReport.calculate(n("1000"), n("1000"), n("100"), n("1000"), n("0"), n("5"));

        assertThat(r.status()).isEqualTo(PerformanceReport.Status.NO_GAIN_OR_LOSS);
    }

    @Test
    void moreThanHalfInOneAssetIsHighConcentration() {
        PerformanceReport r = PerformanceReport.calculate(n("1000"), n("1100"), n("600"), n("1000"), n("0"), n("5"));

        assertThat(r.concentration()).isEqualTo(PerformanceReport.Concentration.HIGH);
    }

    @Test
    void exactlyTwentyFivePercentIsStillGood() {
        PerformanceReport r = PerformanceReport.calculate(n("1000"), n("1100"), n("250"), n("1000"), n("0"), n("5"));

        assertThat(r.concentration()).isEqualTo(PerformanceReport.Concentration.GOOD);
    }

    @Test
    void rejectsInputsThatCannotBeRight() {
        assertThatThrownBy(() -> PerformanceReport.calculate(n("0"), n("1"), n("1"), n("1"), n("0"), n("1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PerformanceReport.calculate(n("1"), n("1"), n("1"), n("0"), n("0"), n("1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PerformanceReport.calculate(n("1"), n("-1"), n("1"), n("1"), n("0"), n("1")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PerformanceReport.calculate(n("1"), n("1"), n("2"), n("1"), n("0"), n("1")))
                .hasMessageContaining("cannot exceed");
        assertThatThrownBy(() -> PerformanceReport.calculate(n("1"), n("1"), n("1"), n("1"), n("0"), n("0")))
                .hasMessageContaining("Volatility");
    }
}
