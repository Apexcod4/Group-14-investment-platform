package com.stockwise;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1","stockwise.admin.email=","stockwise.admin.password="})
@AutoConfigureMockMvc
class AccountsIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Test void accountLifecycleAndAuthorization() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType("application/json").content("{}" )).andExpect(status().isForbidden());
        var result=mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content("{\"name\":\"Ada\",\"email\":\"ada@example.com\",\"password\":\"a-long-password-123\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER")).andExpect(jsonPath("$.passwordHash").doesNotExist()).andReturn();
        var session=(MockHttpSession)result.getRequest().getSession(false);
        mvc.perform(get("/api/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("ada@example.com"));
        mvc.perform(get("/api/admin/users").session(session)).andExpect(status().isForbidden());
        mvc.perform(put("/api/me/goals").session(session).with(csrf()).contentType("application/json").content("{\"budget\":100,\"targetAmount\":5000,\"horizonMonths\":36,\"goal\":\"Save for the future\"}" )).andExpect(status().isOk()).andExpect(jsonPath("$.budget").value(100));
        mvc.perform(put("/api/me/goals").session(session).with(csrf()).contentType("application/json").content("{\"budget\":-1,\"targetAmount\":5000,\"horizonMonths\":36,\"goal\":\"Future\"}" )).andExpect(status().isBadRequest());
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType("application/json").content("{\"answers\":[0,0,0,0,0]}" )).andExpect(status().isOk()).andExpect(jsonPath("$.riskProfile").value("CONSERVATIVE"));
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType("application/json").content("{\"answers\":[3,3,3,3,3]}" )).andExpect(status().isOk()).andExpect(jsonPath("$.riskProfile").value("GROWTH"));
        mvc.perform(post("/api/me/risk").session(session).with(csrf()).contentType("application/json").content("{\"answers\":[4,3,3,3,3]}" )).andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"email\":\"ada@example.com\",\"password\":\"wrong-password\"}" )).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"email\":\"ADA@example.com\",\"password\":\"a-long-password-123\"}" )).andExpect(status().isOk());
    }
    @Test void adminCanManageContentAndDisableExistingSessions() throws Exception {
        var result=mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content("{\"name\":\"Test User\",\"email\":\"disable@example.com\",\"password\":\"a-long-password-123\"}" )).andExpect(status().isCreated()).andReturn();
        var session=(MockHttpSession)result.getRequest().getSession(false);
        var a=new Account();a.name="Admin";a.email="admin@example.com";a.passwordHash="unused-in-mocked-auth";a.role="ADMIN";accounts.save(a);
        var admin=user(a.email).roles("ADMIN");
        mvc.perform(get("/api/admin/users").with(admin)).andExpect(status().isOk());
        var id=accounts.findByEmail("disable@example.com").orElseThrow().id;
        mvc.perform(patch("/api/admin/users/"+a.id).with(admin).with(csrf()).contentType("application/json").content("{\"enabled\":false}")).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/admin/users/"+id).with(admin).with(csrf()).contentType("application/json").content("{\"enabled\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        String body="{\"title\":\"A private draft\",\"category\":\"Basics\",\"summary\":\"Test summary\",\"content\":\"Test body\",\"minutes\":3,\"published\":false}";
        mvc.perform(post("/api/admin/lessons").with(admin).with(csrf()).contentType("application/json").content(body)).andExpect(status().isCreated());
        mvc.perform(get("/api/lessons").with(admin)).andExpect(status().isOk()).andExpect(jsonPath("$[?(@.title == 'A private draft')]").isEmpty());
    }
    @Test void repeatedFailuresTemporarilyLockSignIn() throws Exception {
        String signup="{\"name\":\"Lockout Test\",\"email\":\"lockout@example.com\",\"password\":\"a-long-password-123\"}";
        mvc.perform(post("/api/auth/register").with(csrf()).contentType("application/json").content(signup)).andExpect(status().isCreated());
        for(int i=0;i<5;i++) mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"email\":\"lockout@example.com\",\"password\":\"wrong-password\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content("{\"email\":\"lockout@example.com\",\"password\":\"a-long-password-123\"}")).andExpect(status().isUnauthorized());
        Assertions.assertTrue(accounts.findByEmail("lockout@example.com").orElseThrow().lockedUntil.isAfter(java.time.Instant.now()));
    }
    @Test void credentialsDoNotAppearInDebugRepresentations() {
        String password="example-private-passphrase";
        Assertions.assertFalse(new ApiController.Login("test@example.com",password).toString().contains(password));
        Assertions.assertFalse(new ApiController.Registration("Test","test@example.com",password).toString().contains(password));
    }
}
