package com.kernel.automation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class InvestPlanTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 3, 2, 9, 0);

    private InvestPlan newPlan() {
        return InvestPlan.create(1L, new BigDecimal("5000"), Frequency.WEEKLY, START);
    }

    @Test
    void newPlanIsActiveWithNoFailures() {
        InvestPlan plan = newPlan();
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
        assertThat(plan.getFailedRuns()).isZero();
        assertThat(plan.getNextRun()).isEqualTo(START);
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> InvestPlan.create(null, BigDecimal.TEN, Frequency.WEEKLY, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InvestPlan.create(1L, BigDecimal.ZERO, Frequency.WEEKLY, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InvestPlan.create(1L, new BigDecimal("-1"), Frequency.WEEKLY, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InvestPlan.create(1L, BigDecimal.TEN, null, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> InvestPlan.create(1L, BigDecimal.TEN, Frequency.WEEKLY, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void successMovesToTheNextRunAndClearsFailures() {
        InvestPlan plan = newPlan();
        plan.recordFailure(START);
        plan.recordSuccess(START);
        assertThat(plan.getFailedRuns()).isZero();
        assertThat(plan.getNextRun()).isEqualTo(START.plusWeeks(2)); // failure moved it once, success again
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
    }

    @Test
    void threeFailuresInARowSuspendThePlan() {
        InvestPlan plan = newPlan();
        plan.recordFailure(START);
        plan.recordFailure(START);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
        plan.recordFailure(START);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.SUSPENDED);
        assertThat(plan.getFailedRuns()).isEqualTo(InvestPlan.MAX_FAILED_RUNS);
    }

    @Test
    void aSuccessBetweenFailuresResetsTheCount() {
        InvestPlan plan = newPlan();
        plan.recordFailure(START);
        plan.recordFailure(START);
        plan.recordSuccess(START);
        plan.recordFailure(START);
        plan.recordFailure(START);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
    }

    @Test
    void pauseAndResume() {
        InvestPlan plan = newPlan();
        plan.pause();
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.PAUSED);
        plan.resume(START);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
    }

    @Test
    void resumingASuspendedPlanClearsFailures() {
        InvestPlan plan = newPlan();
        plan.recordFailure(START);
        plan.recordFailure(START);
        plan.recordFailure(START);
        plan.resume(START);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.ACTIVE);
        assertThat(plan.getFailedRuns()).isZero();
    }

    @Test
    void cannotPauseOrResumeInTheWrongState() {
        InvestPlan plan = newPlan();
        assertThatThrownBy(() -> plan.resume(START)).isInstanceOf(IllegalStateException.class); // already active
        plan.pause();
        assertThatThrownBy(plan::pause).isInstanceOf(IllegalStateException.class); // already paused
    }

    @Test
    void cancelledPlanIsFinal() {
        InvestPlan plan = newPlan();
        plan.cancel();
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.CANCELLED);
        assertThatThrownBy(() -> plan.resume(START)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(plan::pause).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(plan::cancel).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pausedPlanCannotRecordRunResults() {
        InvestPlan plan = newPlan();
        plan.pause();
        assertThatThrownBy(() -> plan.recordSuccess(START)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> plan.recordFailure(START)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void resumingAfterALongPauseSkipsTheMissedRuns() {
        InvestPlan plan = newPlan();
        plan.pause();
        plan.resume(START.plusWeeks(10).plusDays(1));
        assertThat(plan.getNextRun()).isEqualTo(START.plusWeeks(11)); // same weekday and time, first one still to come
    }

    @Test
    void resumingBeforeTheNextRunLeavesItWhereItWas() {
        InvestPlan plan = newPlan();
        plan.pause();
        plan.resume(START.minusDays(1));
        assertThat(plan.getNextRun()).isEqualTo(START);
    }

    @Test
    void anOverdueRunIsFollowedByOneInTheFuture() {
        InvestPlan plan = newPlan();
        plan.recordSuccess(START.plusWeeks(5));
        assertThat(plan.getNextRun()).isEqualTo(START.plusWeeks(6));
    }

    @Test
    void anAmountTooSmallOrFinerThanAKoboIsRefused() {
        for (String bad : new String[] {"0.01", "99.99", "100.005"}) {
            assertThatThrownBy(() -> InvestPlan.create(1L, new BigDecimal(bad), Frequency.WEEKLY, START))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(InvestPlan.create(1L, new BigDecimal("100"), Frequency.WEEKLY, START).getAmount()).isEqualByComparingTo("100");
    }
}
