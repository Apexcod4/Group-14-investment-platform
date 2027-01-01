package com.kernel.portfolio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Creating a portfolio pays from the wallet, stores holdings, and belongs to one member. */
@SpringBootTest(properties = "kernel.fx.usd-ngn=1500")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PortfolioApiTest {

    private static final String JSON = "application/json";

    @Autowired MockMvc mvc;
    @Autowired PortfolioRepository portfolios;
    @Autowired com.kernel.asset.AssetRepository assets;

    private MockHttpSession registerWithWallet(String email, String fund) throws Exception {
        var result = mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Member\",\"email\":\"" + email + "\",\"password\":\"a-long-password-123\"}"))
                .andExpect(status().isCreated()).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(post("/api/wallet/create").session(session).with(csrf())).andExpect(status().isOk());
        if (fund != null) {
            mvc.perform(post("/api/wallet/fund").session(session).with(csrf()).param("amount", fund)).andExpect(status().isOk());
        }
        return session;
    }

    /** Units 3000 naira buys of a naira asset right now, whatever its price (sample or loaded from a price file). */
    private double unitsFor(String symbol, int naira) {
        return new java.math.BigDecimal(naira)
                .divide(assets.findBySymbol(symbol).orElseThrow().getLastPrice(), 6, java.math.RoundingMode.DOWN).doubleValue();
    }

    private static String body(String name, String items) {
        return "{\"name\":\"" + name + "\",\"items\":" + items + "}";
    }

    @Test
    void createPaysFromTheWalletAndStoresHoldings() throws Exception {
        var s = registerWithWallet("pf-a@example.com", "10000");

        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("Starter", "[{\"symbol\":\"GTCO\",\"amount\":3000},{\"symbol\":\"mtnn\",\"amount\":2000}]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Starter"))
                .andExpect(jsonPath("$.holdings.length()").value(2))
                .andExpect(jsonPath("$.holdings[0].symbol").value("GTCO"))
                .andExpect(jsonPath("$.holdings[0].units").value(org.hamcrest.Matchers.closeTo(unitsFor("GTCO", 3000), 0.001)))
                .andExpect(jsonPath("$.invested").value(org.hamcrest.Matchers.closeTo(5000.0, 1.0)));

        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(5000));
        mvc.perform(get("/api/portfolios").session(s)).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void notEnoughMoneyCreatesNothing() throws Exception {
        var s = registerWithWallet("pf-b@example.com", "1000");
        long before = portfolios.count();

        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("Too big", "[{\"symbol\":\"GTCO\",\"amount\":5000}]")))
                .andExpect(status().isBadRequest())
                .andExpect(r -> assertThat(r.getResolvedException()).hasMessageContaining("Insufficient funds"));

        assertThat(portfolios.count()).isEqualTo(before);
        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(1000));
    }

    @Test
    void badInputIsRejectedBeforeAnyMoneyMoves() throws Exception {
        var s = registerWithWallet("pf-c@example.com", "10000");

        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("X", "[{\"symbol\":\"NOPE\",\"amount\":100}]"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("X", "[{\"symbol\":\"GTCO\",\"amount\":-5}]"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("X", "[{\"symbol\":\"GTCO\",\"amount\":10.123}]"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("X", "[]"))).andExpect(status().isBadRequest());

        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(10000));
    }

    @Test
    void aPortfolioBelongsToOneMemberAndNeedsASignIn() throws Exception {
        var ada = registerWithWallet("pf-d@example.com", "5000");
        var bola = registerWithWallet("pf-e@example.com", null);
        mvc.perform(get("/api/portfolios")).andExpect(status().isUnauthorized());

        var created = mvc.perform(post("/api/portfolios").session(ada).with(csrf()).contentType(JSON)
                        .content(body("Mine", "[{\"symbol\":\"GTCO\",\"amount\":1000}]")))
                .andExpect(status().isCreated()).andReturn();
        String id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(created.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(get("/api/portfolios/" + id).session(ada)).andExpect(status().isOk());
        mvc.perform(get("/api/portfolios/" + id).session(bola)).andExpect(status().isNotFound());
        mvc.perform(get("/api/portfolios").session(bola)).andExpect(jsonPath("$.length()").value(0));

        String plan = "{\"portfolioId\":" + id + ",\"amount\":500,\"frequency\":\"WEEKLY\",\"firstRun\":\"2030-01-01T09:00:00\"}";
        mvc.perform(post("/api/plans").session(ada).with(csrf()).contentType(JSON).content(plan)).andExpect(status().isCreated());
    }

    @Test
    void usAssetsAreBoughtInNairaAtTheConfiguredRate() throws Exception {
        // works whether the price is the sample value or a real close loaded from a local price file
        var aapl = assets.findBySymbol("AAPL").orElseThrow();
        java.math.BigDecimal oneShareInNaira = aapl.getLastPrice().multiply(new java.math.BigDecimal("1500"))
                .setScale(2, java.math.RoundingMode.DOWN);
        var s = registerWithWallet("pf-fx@example.com", oneShareInNaira.add(java.math.BigDecimal.TEN).toPlainString());

        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("Dollar", "[{\"symbol\":\"AAPL\",\"amount\":" + oneShareInNaira.toPlainString() + "}]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.holdings[0].currency").value("USD"))
                .andExpect(jsonPath("$.holdings[0].units").value(org.hamcrest.Matchers.closeTo(1.0, 0.001)))
                .andExpect(jsonPath("$.holdings[0].valueNaira").value(org.hamcrest.Matchers.closeTo(oneShareInNaira.doubleValue(), 1.0)));
    }

    @Test
    void performanceIsWorkedOutFromTheRealHoldings() throws Exception {
        var ada = registerWithWallet("pf-perf@example.com", "10000");
        var bola = registerWithWallet("pf-perf2@example.com", null);
        var created = mvc.perform(post("/api/portfolios").session(ada).with(csrf()).contentType(JSON)
                        .content(body("Perf", "[{\"symbol\":\"GTCO\",\"amount\":3000},{\"symbol\":\"MTNN\",\"amount\":1000}]")))
                .andExpect(status().isCreated()).andReturn();
        String id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(created.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(get("/api/portfolios/" + id + "/performance").session(ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invested").value(org.hamcrest.Matchers.closeTo(4000.0, 1.0)))
                .andExpect(jsonPath("$.gain").value(org.hamcrest.Matchers.closeTo(0.0, 1.0)))
                .andExpect(jsonPath("$.largestHolding").value("GTCO"))
                .andExpect(jsonPath("$.concentrationPercent").value(org.hamcrest.Matchers.closeTo(75.0, 0.5)))
                .andExpect(jsonPath("$.concentration").value("HIGH"));
        mvc.perform(get("/api/portfolios/" + id + "/performance").session(bola)).andExpect(status().isNotFound());
    }

    @Test
    void anOrderTooSmallToBuyAnythingIsRefusedAndCostsNothing() throws Exception {
        var s = registerWithWallet("pf-tiny@example.com", "10000");
        for (String items : new String[] {"[{\"symbol\":\"AAPL\",\"amount\":0.01}]", "[{\"symbol\":\"GTCO\",\"amount\":999.99}]",
                "[{\"symbol\":\"GTCO\",\"amount\":5000},{\"symbol\":\"VOO\",\"amount\":1}]"}) {
            mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON).content(body("Tiny", items)))
                    .andExpect(status().isBadRequest())
                    .andExpect(r -> assertThat(r.getResolvedException()).hasMessageContaining("smallest order"));
        }
        mvc.perform(get("/api/wallet").session(s)).andExpect(jsonPath("$.balance").value(10000));
        // the same asset listed twice counts as one order
        mvc.perform(post("/api/portfolios").session(s).with(csrf()).contentType(JSON)
                        .content(body("Twice", "[{\"symbol\":\"VOO\",\"amount\":500},{\"symbol\":\"voo\",\"amount\":500}]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.holdings[0].units").value(org.hamcrest.Matchers.greaterThan(0.0)));
    }
}
