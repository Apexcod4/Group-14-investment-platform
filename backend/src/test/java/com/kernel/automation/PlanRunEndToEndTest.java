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
    @Autowired InvestPlanService planService;
    @Autowired InvestPlanRepository plans;
    @Autowired HoldingRepository holdings;
    @Autowired AssetRepository assets;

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
        var plan = planService.create(pf, new BigDecimal("1000"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0));

        RunSummary summary = runner.runDuePlans();

        assertThat(summary.succeeded()).isGreaterThanOrEqualTo(1);
        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(5000));
        assertThat(units(pf, "GTCO")).isCloseTo(gtcoBefore + bought("GTCO", 750), org.assertj.core.data.Offset.offset(0.001));
        assertThat(units(pf, "MTNN")).isCloseTo(mtnnBefore + bought("MTNN", 250), org.assertj.core.data.Offset.offset(0.001));
        assertThat(plans.findById(plan.getId()).orElseThrow().getNextRun()).isAfter(LocalDateTime.of(2020, 1, 1, 9, 0));
    }

    @Test
    void aPlanTheWalletCannotCoverBuysNothingAndCountsAsFailed() throws Exception {
        var s = memberWithWallet("run-b@example.com", "4000");
        long pf = portfolio(s); // spends all 4000, leaving 0
        double gtcoBefore = units(pf, "GTCO");
        var plan = planService.create(pf, new BigDecimal("1000"), Frequency.WEEKLY, LocalDateTime.of(2020, 1, 1, 9, 0));

        runner.runDuePlans();

        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(0));
        assertThat(units(pf, "GTCO")).isEqualTo(gtcoBefore);
        assertThat(plans.findById(plan.getId()).orElseThrow().getFailedRuns()).isEqualTo(1);
    }
}
