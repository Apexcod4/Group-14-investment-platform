package com.kernel.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kernel.wallet.WalletService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Sign-in, profile, quiz, learning hub and admin, end to end on the real schema (Flyway V1 to V3 on H2).
 * These tests commit their data, so every test uses its own email address.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountIntegrationTest {

    private static final String JSON = "application/json";
    private static final String PASSWORD = "a-long-password-123";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository users;
    @Autowired RiskProfileRepository risks;
    @Autowired WalletService wallets;
    @Autowired PasswordEncoder passwords;

    private MockHttpSession register(String email) throws Exception {
        var result = mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Test Member\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private RequestPostProcessor asAdmin(String email) {
        users.save(UserAccount.admin("Admin", email, passwords.encode(PASSWORD)));
        return user(email).roles("ADMIN");
    }

    @Test
    void accountLifecycleAndAuthorization() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(JSON).content("{}")).andExpect(status().isForbidden()); // no CSRF token

        var result = mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Ada\",\"email\":\"ada@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INVESTOR"))
                .andExpect(jsonPath("$.currency").value("NGN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);

        mvc.perform(get("/api/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@example.com"));
        mvc.perform(get("/api/admin/users").session(session)).andExpect(status().isForbidden());

        mvc.perform(put("/api/me/profile").session(session).with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Ada Obi\",\"experience\":\"INTERMEDIATE\",\"currency\":\"USD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ada Obi"))
                .andExpect(jsonPath("$.currency").value("USD"));
        mvc.perform(put("/api/me/profile").session(session).with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Ada\",\"experience\":\"WIZARD\",\"currency\":\"USD\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/me/goals").session(session).with(csrf()).contentType(JSON)
                        .content("{\"budget\":100,\"targetAmount\":5000,\"horizonMonths\":36,\"goal\":\"Save for the future\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.budget").value(100));
        mvc.perform(put("/api/me/goals").session(session).with(csrf()).contentType(JSON)
                        .content("{\"budget\":-1,\"targetAmount\":5000,\"horizonMonths\":36,\"goal\":\"Future\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType(JSON).content("{\"answers\":[0,0,0,0,0]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskProfile").value("CONSERVATIVE"));
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType(JSON).content("{\"answers\":[3,3,3,3,3]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskProfile").value("GROWTH"))
                .andExpect(jsonPath("$.riskScore").value(15));
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType(JSON).content("{\"answers\":[4,3,3,3,3]}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                        .content("{\"email\":\"ada@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                        .content("{\"email\":\"ADA@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void everyQuizAttemptIsKeptAndTheNewestIsTheCurrentProfile() throws Exception {
        var session = register("quiz@example.com");
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType(JSON).content("{\"answers\":[1,1,1,1,1]}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType(JSON).content("{\"answers\":[2,2,2,2,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskProfile").value("MODERATE"));

        Long id = users.findByEmail("quiz@example.com").orElseThrow().getId();
        assertThat(risks.countByUserId(id)).isEqualTo(2);
        mvc.perform(get("/api/me").session(session)).andExpect(jsonPath("$.riskScore").value(10));
    }

    @Test
    void registrationNeverCreatesAnAdministratorEvenIfAskedTo() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Sneaky\",\"email\":\"sneaky@example.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INVESTOR"));
    }

    @Test
    void aWeakOrDuplicateRegistrationIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Short\",\"email\":\"short@example.com\",\"password\":\"too-short\"}"))
                .andExpect(status().isBadRequest());
        register("twice@example.com");
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(JSON)
                        .content("{\"name\":\"Again\",\"email\":\"TWICE@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists."));
    }

    @Test
    void adminCanDisableAMemberAndTheirSessionEndsAtOnce() throws Exception {
        var session = register("disable@example.com");
        var admin = asAdmin("admin1@example.com");
        Long memberId = users.findByEmail("disable@example.com").orElseThrow().getId();
        Long adminId = users.findByEmail("admin1@example.com").orElseThrow().getId();

        mvc.perform(get("/api/admin/users").with(admin)).andExpect(status().isOk());
        mvc.perform(patch("/api/admin/users/" + adminId).with(admin).with(csrf()).contentType(JSON).content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest()); // an admin cannot disable themselves
        mvc.perform(patch("/api/admin/users/" + memberId).with(admin).with(csrf()).contentType(JSON).content("{\"enabled\":false}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                        .content("{\"email\":\"disable@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void draftLessonsAreHiddenFromMembersAndAdminsCanManageLessons() throws Exception {
        var session = register("reader@example.com");
        var admin = asAdmin("admin2@example.com");
        String draft = "{\"title\":\"A private draft\",\"category\":\"Basics\",\"summary\":\"Test summary\","
                + "\"content\":\"Test body\",\"minutes\":3,\"published\":false}";

        mvc.perform(post("/api/admin/lessons").session(session).with(csrf()).contentType(JSON).content(draft))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/lessons").with(admin).with(csrf()).contentType(JSON).content(draft))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/lessons").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.title == 'A private draft')]").isEmpty())
                .andExpect(jsonPath("$[?(@.title == 'Understanding bulls and bears')]").isNotEmpty());
        mvc.perform(get("/api/admin/lessons").with(admin))
                .andExpect(jsonPath("$[?(@.title == 'A private draft')]").isNotEmpty());
    }

    @Test
    void theLearningHubAndQuizQuestionsNeedASignIn() throws Exception {
        mvc.perform(get("/api/lessons")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/risk/questions")).andExpect(status().isUnauthorized());
        var session = register("learner@example.com");
        mvc.perform(get("/api/risk/questions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void repeatedFailuresTemporarilyLockSignIn() throws Exception {
        register("lockout@example.com");
        String wrong = "{\"email\":\"lockout@example.com\",\"password\":\"wrong-password\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON).content(wrong)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(JSON)
                        .content("{\"email\":\"lockout@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized()); // the right password is refused while locked

        var account = users.findByEmail("lockout@example.com").orElseThrow();
        assertThat(account.isLocked(LocalDateTime.now(java.time.ZoneOffset.UTC))).isTrue();
    }

    @Test
    void aRegisteredAccountCanOwnAWallet() throws Exception {
        register("wallet@example.com");
        Long id = users.findByEmail("wallet@example.com").orElseThrow().getId();

        var wallet = wallets.createWallet(id);

        assertThat(wallet.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void credentialsDoNotAppearInDebugRepresentations() {
        String password = "example-private-passphrase";
        assertThat(new AccountRequests.Login("test@example.com", password).toString()).doesNotContain(password);
        assertThat(new AccountRequests.Registration("Test", "test@example.com", password).toString()).doesNotContain(password);
    }
}
