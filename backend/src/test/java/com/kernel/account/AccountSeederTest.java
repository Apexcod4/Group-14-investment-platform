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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** The first administrator is created from ADMIN_EMAIL and ADMIN_PASSWORD, and can then really sign in. */
@SpringBootTest(properties = {
        "kernel.admin.email=Boss@Example.com",
        "kernel.admin.password=a-long-admin-passphrase"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountSeederTest {

    @Autowired MockMvc mvc;

    @Test
    void theConfiguredAdministratorCanSignInAndUseAdminRoutes() throws Exception {
        var result = mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json")
                        .content("{\"email\":\"boss@example.com\",\"password\":\"a-long-admin-passphrase\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);

        mvc.perform(get("/api/admin/users").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'boss@example.com')]").isNotEmpty());
    }
}
