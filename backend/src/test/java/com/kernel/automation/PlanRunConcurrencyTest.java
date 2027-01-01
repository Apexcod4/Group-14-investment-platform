package com.kernel.automation;

import static org.assertj.core.api.Assertions.assertThat;

import com.kernel.wallet.WalletService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.mock.mockito.SpyBean;

/** A scheduled run and the member's own actions can happen at the same moment. Neither may undo the other. */
@SpringBootTest(properties = {"kernel.automation.enabled=true", "kernel.automation.cron=-",
        "spring.datasource.url=jdbc:h2:mem:plan-races;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"})
@ActiveProfiles("test")
class PlanRunConcurrencyTest {

    @Autowired PlanRunService runner;
    @Autowired InvestPlanService service;
    @Autowired InvestPlanRepository plans;
    @Autowired WalletService wallet;
    @Autowired JdbcTemplate jdbc;
    @SpyBean PortfolioPlanExecutor executor;

    private long userWithWallet(String email, String balance) {
        jdbc.update("insert into users (name, email, password_hash) values ('T', ?, 'x')", email);
        long userId = jdbc.queryForObject("select id from users where email = ?", Long.class, email);
        wallet.createWallet(userId);
        wallet.credit(userId, new BigDecimal(balance), "START-" + email);
        return userId;
    }

    private InvestPlan duePlan(long userId) {
        jdbc.update("insert into portfolios (user_id, name, target_weights) values (?, 'P', '{\"GTCO\":1}')", userId);
        long portfolioId = jdbc.queryForObject("select max(id) from portfolios where user_id = ?", Long.class, userId);
        return plans.save(InvestPlan.create(portfolioId, new BigDecimal("100"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0)));
    }

    @Test
    void topUpsDuringARunAreNeverLost() throws Exception {
        long userId = userWithWallet("race@example.com", "10000");
        for (int i = 0; i < 60; i++) duePlan(userId);
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            Future<RunSummary> run = pool.submit(runner::runDuePlans);
            List<Future<?>> topUps = new ArrayList<>();
            for (int i = 0; i < 120; i++) {
                String reference = "RACE-" + i;
                topUps.add(pool.submit(() -> wallet.credit(userId, new BigDecimal("50"), reference)));
            }
            for (Future<?> f : topUps) f.get(30, TimeUnit.SECONDS);
            assertThat(run.get(30, TimeUnit.SECONDS).succeeded()).isEqualTo(60);
        }
        // 10,000 to start, 120 top-ups of 50 in, 60 runs of 100 out
        assertThat(wallet.getWallet(userId).getBalance()).isEqualByComparingTo("10000");
    }

    @Test
    void cancellingDuringARunStaysCancelled() throws Exception {
        InvestPlan plan = duePlan(userWithWallet("cancel@example.com", "1000"));
        AtomicReference<CompletableFuture<?>> cancel = new AtomicReference<>();
        Mockito.doAnswer(call -> {
            cancel.set(CompletableFuture.runAsync(() -> service.cancel(plan.getId())));
            Thread.sleep(300); // long enough for the cancel to get in first if nothing made it wait
            return call.callRealMethod();
        }).when(executor).execute(ArgumentMatchers.argThat(p -> p != null && plan.getId().equals(p.getId())));

        runner.runDuePlans();
        cancel.get().get(20, TimeUnit.SECONDS);

        assertThat(plans.findById(plan.getId()).orElseThrow().getStatus()).isEqualTo(PlanStatus.CANCELLED);
    }
}
