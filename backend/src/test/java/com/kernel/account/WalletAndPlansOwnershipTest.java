package com.kernel.account;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The wallet and plans belong to the signed-in member: no sign-in, no access; someone else's data looks absent. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalletAndPlansOwnershipTest {

    private static final String JSON = "application/json";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository users;
    @Autowired JdbcTemplate jdbc;

    private MockHttpSession register(String email) throws Exception {
        var result = mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Member\",\"email\":\"" + email + "\",\"password\":\"a-long-password-123\"}"))
                .andExpect(status().isCreated()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Long portfolioFor(String email) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        jdbc.update("insert into portfolios (user_id, name) values (?, 'Mine')", userId);
        return jdbc.queryForObject("select max(id) from portfolios where user_id = ?", Long.class, userId);
    }

    @Test
    void walletNeedsASignInAndIsTheMembersOwn() throws Exception {
        mvc.perform(get("/api/wallet")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/wallet/fund").with(csrf()).param("amount", "500")).andExpect(status().isUnauthorized());

        var ada = register("wallet-a@example.com");
        var bola = register("wallet-b@example.com");
        mvc.perform(post("/api/wallet/create").session(ada).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/wallet/create").session(bola).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/wallet/fund").session(ada).with(csrf()).param("amount", "500")).andExpect(status().isOk());

        mvc.perform(get("/api/wallet").session(ada)).andExpect(jsonPath("$.balance").value(500));
        mvc.perform(get("/api/wallet").session(bola)).andExpect(jsonPath("$.balance").value(0));
        mvc.perform(get("/api/wallet/transactions").session(bola)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void aMemberCanRunPlansOnTheirOwnPortfolioButNotSomeoneElses() throws Exception {
        var ada = register("plan-a@example.com");
        var bola = register("plan-b@example.com");
        Long adaPortfolio = portfolioFor("plan-a@example.com");
        String body = "{\"portfolioId\":" + adaPortfolio + ",\"amount\":1000,\"frequency\":\"MONTHLY\",\"firstRun\":\"2030-01-01T09:00:00\"}";

        mvc.perform(post("/api/plans").with(csrf()).contentType(JSON).content(body)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/plans").session(bola).with(csrf()).contentType(JSON).content(body)).andExpect(status().isNotFound());

        var created = mvc.perform(post("/api/plans").session(ada).with(csrf()).contentType(JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        String id = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(created.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(get("/api/plans/" + id).session(ada)).andExpect(status().isOk());
        mvc.perform(get("/api/plans/" + id).session(bola)).andExpect(status().isNotFound());
        mvc.perform(post("/api/plans/" + id + "/pause").session(bola).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/api/plans/" + id + "/pause").session(ada).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAUSED"));
    }

    @Test
    void listingPlansShowsOnlyTheMembersOwn() throws Exception {
        mvc.perform(get("/api/plans")).andExpect(status().isUnauthorized());

        var ada = register("planlist-a@example.com");
        var bola = register("planlist-b@example.com");
        Long adaPortfolio = portfolioFor("planlist-a@example.com");
        String body = "{\"portfolioId\":" + adaPortfolio + ",\"amount\":1000,\"frequency\":\"WEEKLY\",\"firstRun\":\"2030-01-01T09:00:00\"}";
        mvc.perform(post("/api/plans").session(ada).with(csrf()).contentType(JSON).content(body)).andExpect(status().isCreated());

        mvc.perform(get("/api/plans").session(ada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].portfolioId").value(adaPortfolio.intValue()));
        mvc.perform(get("/api/plans").session(bola)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void lessonProgressIsEachMembersOwnAndSafeToRepeat() throws Exception {
        mvc.perform(get("/api/lessons/completed")).andExpect(status().isUnauthorized());

        var ada = register("learn-a@example.com");
        var bola = register("learn-b@example.com");
        Long lesson = jdbc.queryForObject("select min(id) from lessons where published = true", Long.class);

        mvc.perform(post("/api/lessons/" + lesson + "/complete").with(csrf())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/lessons/completed").session(ada)).andExpect(jsonPath("$.length()").value(0));

        mvc.perform(post("/api/lessons/" + lesson + "/complete").session(ada).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/lessons/" + lesson + "/complete").session(ada).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(get("/api/lessons/completed").session(ada)).andExpect(jsonPath("$[0]").value(lesson.intValue()));
        mvc.perform(get("/api/lessons/completed").session(bola)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/lessons/999999/complete").session(ada).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void twoMembersCanUseTheSameReferenceAndARetryIsNotCreditedTwice() throws Exception {
        var ada = register("ref-a@example.com");
        var bola = register("ref-b@example.com");
        for (var member : new MockHttpSession[] {ada, bola}) {
            mvc.perform(post("/api/wallet/create").session(member).with(csrf())).andExpect(status().isOk());
            for (int attempt = 0; attempt < 2; attempt++) {
                mvc.perform(post("/api/wallet/fund").session(member).with(csrf()).param("amount", "500").param("reference", "top-up-1"))
                        .andExpect(status().isOk());
            }
            mvc.perform(get("/api/wallet").session(member)).andExpect(jsonPath("$.balance").value(500));
            mvc.perform(get("/api/wallet/transactions").session(member)).andExpect(jsonPath("$.length()").value(1));
        }
        mvc.perform(post("/api/wallet/fund").session(ada).with(csrf()).param("amount", "500").param("reference", "x".repeat(41)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aMemberCannotTakeAReferenceKernelUsesForPlans() throws Exception {
        var ada = register("ref-c@example.com");
        mvc.perform(post("/api/wallet/create").session(ada).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/wallet/fund").session(ada).with(csrf()).param("amount", "500").param("reference", "PLAN-1-2030-01-01T09:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value(org.hamcrest.Matchers.startsWith("FUND-U")));
    }
}
