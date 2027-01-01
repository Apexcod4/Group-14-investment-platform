package com.kernel.automation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.kernel.asset.AssetRepository;
import com.kernel.portfolio.HoldingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** A due plan really takes money from the wallet and adds units to the portfolio's holdings. */
@SpringBootTest(properties = "kernel.automation.enabled=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlanRunEndToEndTest {

    private static final String JSON = "application/json";

    @Autowired MockMvc mvc;
    @Autowired PlanRunService runner;
    @Autowired InvestPlanRepository plans;
    @Autowired HoldingRepository holdings;
    @Autowired AssetRepository assets;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    private MockHttpSession memberWithWallet(String email, String fund) throws Exception {
        var r = mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"M\",\"email\":\"" + email + "\",\"password\":\"a-long-password-123\"}"))
                .andExpect(status().isCreated()).andReturn();
        var s = (MockHttpSession) r.getRequest().getSession(false);
        mvc.perform(post("/api/wallet/create").session(s).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/wallet/fund").session(s).with(csrf()).param("amount", fund)).andExpect(status().isOk());
        return s;
    }

    /** Buys 3000 GTCO + 1000 MTNN (weights 0.75 and 0.25) and returns the portfolio id. */
    private long portfolio(MockHttpSession s) throws Exception {
        var r = mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content("{\"name\":\"P\",\"items\":[{\"symbol\":\"GTCO\",\"amount\":3000},{\"symbol\":\"MTNN\",\"amount\":1000}]}"))
                .andExpect(status().isCreated()).andReturn();
        return JsonMapper.builder().build().readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private double units(long portfolioId, String symbol) {
        long assetId = assets.findBySymbol(symbol).orElseThrow().getId();
        return holdings.findByPortfolioIdAndAssetId(portfolioId, assetId).orElseThrow().getUnits().doubleValue();
    }

    private double bought(String symbol, int naira) {
        return new BigDecimal(naira).divide(assets.findBySymbol(symbol).orElseThrow().getLastPrice(), 6, RoundingMode.DOWN).doubleValue();
    }

    @Test
    void aDuePlanChargesTheWalletAndAddsUnitsByWeight() throws Exception {
        var s = memberWithWallet("run-a@example.com", "10000");
        long pf = portfolio(s); // spends 4000, leaving 6000
        double gtcoBefore = units(pf, "GTCO");
        double mtnnBefore = units(pf, "MTNN");
        var plan = plans.save(InvestPlan.create(pf, new BigDecimal("1000"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0)));

        RunSummary summary = runner.runDuePlans();

        assertThat(summary.succeeded()).isGreaterThanOrEqualTo(1);
        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(5000));
        assertThat(units(pf, "GTCO")).isCloseTo(gtcoBefore + bought("GTCO", 750), org.assertj.core.data.Offset.offset(0.001));
        assertThat(units(pf, "MTNN")).isCloseTo(mtnnBefore + bought("MTNN", 250), org.assertj.core.data.Offset.offset(0.001));
        assertThat(plans.findById(plan.getId()).orElseThrow().getNextRun()).isAfter(LocalDateTime.now(java.time.ZoneOffset.UTC));

        runner.runDuePlans(); // years overdue, but it is charged once, not once per missed week
        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(5000));
    }

    @Test
    void aPlanCannotStartInThePast() throws Exception {
        var s = memberWithWallet("run-c@example.com", "5000");
        long pf = portfolio(s);
        mvc.perform(post("/api/plans").session(s).with(csrf()).contentType(JSON)
                        .content("{\"portfolioId\":" + pf + ",\"amount\":1000,\"frequency\":\"WEEKLY\",\"firstRun\":\"2020-01-01T09:00:00\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Choose a first run in the future."));
    }

    @Test
    void aPlanTheWalletCannotCoverBuysNothingAndCountsAsFailed() throws Exception {
        var s = memberWithWallet("run-b@example.com", "4000");
        long pf = portfolio(s); // spends all 4000, leaving 0
        double gtcoBefore = units(pf, "GTCO");
        var plan = plans.save(InvestPlan.create(pf, new BigDecimal("1000"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0)));

        runner.runDuePlans();

        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(0));
        assertThat(units(pf, "GTCO")).isEqualTo(gtcoBefore);
        assertThat(plans.findById(plan.getId()).orElseThrow().getFailedRuns()).isEqualTo(1);
    }

    @Test
    void aDisabledMemberIsNotChargedAndPicksUpAgainWhenEnabled() throws Exception {
        var s = memberWithWallet("run-d@example.com", "10000");
        long pf = portfolio(s); // leaves 6000
        var plan = plans.save(InvestPlan.create(pf, new BigDecimal("1000"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0)));
        long userId = jdbc.queryForObject("select id from users where email = 'run-d@example.com'", Long.class);

        jdbc.update("update users set enabled = false where id = ?", userId);
        runner.runDuePlans();
        assertThat(balance(userId)).isEqualByComparingTo("6000");
        var skipped = plans.findById(plan.getId()).orElseThrow();
        assertThat(skipped.getFailedRuns()).isZero();
        assertThat(skipped.getNextRun()).isAfter(LocalDateTime.now(java.time.ZoneOffset.UTC));

        jdbc.update("update users set enabled = true where id = ?", userId);
        runner.runDuePlans(); // nothing is owed for the time they were disabled
        assertThat(balance(userId)).isEqualByComparingTo("6000");

        jdbc.update("update invest_plans set next_run = ? where id = ?", LocalDateTime.of(2020, 1, 1, 9, 0), plan.getId());
        runner.runDuePlans();
        assertThat(balance(userId)).isEqualByComparingTo("5000");
    }

    @Test
    void everyNairaOfASmallPlanBuysSomething() throws Exception {
        var s = memberWithWallet("run-e@example.com", "5000");
        long userId = jdbc.queryForObject("select id from users where email = 'run-e@example.com'", Long.class);
        // 0.1% of NGN 100 is 10 kobo of a US fund, which is less than a millionth of a unit
        jdbc.update("insert into portfolios (user_id, name, target_weights) values (?, 'Tiny', '{\"GTCO\":0.999,\"VOO\":0.001}')", userId);
        long pf = jdbc.queryForObject("select max(id) from portfolios where user_id = ?", Long.class, userId);
        plans.save(InvestPlan.create(pf, new BigDecimal("100"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0)));

        runner.runDuePlans();

        assertThat(balance(userId)).isEqualByComparingTo("4900");
        assertThat(holdings.findByPortfolioId(pf)).hasSize(1).allMatch(h -> h.getUnits().signum() > 0);
        assertThat(units(pf, "GTCO")).isCloseTo(bought("GTCO", 100), org.assertj.core.data.Offset.offset(0.000001));
    }

    private BigDecimal balance(long userId) {
        return jdbc.queryForObject("select balance from wallets where user_id = ?", BigDecimal.class, userId);
    }
}
