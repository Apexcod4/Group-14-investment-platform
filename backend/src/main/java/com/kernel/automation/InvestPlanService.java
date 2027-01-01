package com.kernel.automation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Investor-facing actions on plans: create, view, pause, resume, cancel. */
@Service
@Transactional
public class InvestPlanService {

    private final InvestPlanRepository plans;
    private final Clock clock;

    public InvestPlanService(InvestPlanRepository plans, Clock clock) {
        this.plans = plans;
        this.clock = clock;
    }

    public InvestPlan create(Long portfolioId, BigDecimal amount, Frequency frequency, LocalDateTime firstRun) {
        if (firstRun != null && firstRun.isBefore(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("Choose a first run in the future.");
        }
        return plans.save(InvestPlan.create(portfolioId, amount, frequency, firstRun));
    }

    @Transactional(readOnly = true)
    public InvestPlan get(Long id) {
        return plans.findById(id).orElseThrow(() -> new NoSuchElementException("Plan " + id + " not found"));
    }

    private InvestPlan getForUpdate(Long id) {
        return plans.findByIdForUpdate(id).orElseThrow(() -> new NoSuchElementException("Plan " + id + " not found"));
    }

    public InvestPlan pause(Long id) {
        InvestPlan plan = getForUpdate(id);
        plan.pause();
        return plan;
    }

    public InvestPlan resume(Long id) {
        InvestPlan plan = getForUpdate(id);
        plan.resume(LocalDateTime.now(clock));
        return plan;
    }

    public InvestPlan cancel(Long id) {
        InvestPlan plan = getForUpdate(id);
        plan.cancel();
        return plan;
    }
}
