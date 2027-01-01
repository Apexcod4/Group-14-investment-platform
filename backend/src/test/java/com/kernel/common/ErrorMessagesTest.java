package com.kernel.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.kernel.account.AccountService;
import com.kernel.wallet.WalletService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.mock.mockito.SpyBean;

/** What an error reply says. Uses a real server, because MockMvc never builds the server's own error replies. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ErrorMessagesTest {

    private static final String PASSWORD = "a-long-password-123";
    private static final Pattern INTERNALS = Pattern.compile(
            "(?i)sql|constraint|insert into|java|kernel\\.|springframework|exception|deserialize|convert|input string|static resource|parse");

    @LocalServerPort int port;
    @Autowired AccountService accounts;
    @SpyBean WalletService wallets;

    private final HttpClient http = HttpClient.newBuilder().cookieHandler(new java.net.CookieManager()).build();
    private String csrfHeader;
    private String csrf;

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json").header("Accept", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body == null ? "" : body));
        if (csrf != null) request.header(csrfHeader, csrf);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private void refreshCsrf() throws Exception {
        String body = send("GET", "/api/auth/csrf", null).body();
        csrf = com.jayway.jsonpath.JsonPath.read(body, "$.token");
        csrfHeader = com.jayway.jsonpath.JsonPath.read(body, "$.headerName");
    }

    @BeforeEach
    void signIn() throws Exception {
        String email = "errors-" + java.util.UUID.randomUUID() + "@example.com";
        accounts.register("Errors", email, PASSWORD);
        refreshCsrf();
        assertThat(send("POST", "/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}")
                .statusCode()).isEqualTo(200);
        refreshCsrf();
        assertThat(send("POST", "/api/wallet/create", null).statusCode()).isEqualTo(200);
    }

    @Test
    void aDatabaseErrorIsNotShownToTheMember() throws Exception {
        Mockito.doThrow(new DataIntegrityViolationException("could not execute statement [SQL insert into transactions]"))
                .when(wallets).credit(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        var reply = send("POST", "/api/wallet/fund?amount=5000", null);
        assertThat(reply.statusCode()).isEqualTo(500);
        assertThat(reply.body()).contains(SafeErrorAttributes.SERVER_ERROR).doesNotContainPattern(INTERNALS);
    }

    @Test
    void ourOwnMessagesStillReachTheMember() throws Exception {
        assertThat(send("POST", "/api/wallet/fund?amount=1", null).body()).contains("The minimum amount you can add is NGN 100");
        assertThat(send("GET", "/api/plans/999999", null).body()).contains("Plan not found.");
        assertThat(send("GET", "/api/assets/NOPE/history", null).body()).contains("Unknown asset NOPE");
    }

    @Test
    void requestsWeCannotReadGetAPlainReply() throws Exception {
        String[][] requests = {
            {"POST", "/api/wallet/fund?amount=lots", null},
            {"POST", "/api/wallet/fund", null},
            {"GET", "/api/plans/abc", null},
            {"GET", "/api/portfolios/abc", null},
            {"POST", "/api/plans", "{\"portfolioId\":1,\"amount\":1000,\"frequency\":\"HOURLY\",\"firstRun\":\"soon\"}"},
            {"POST", "/api/portfolios", "{not json"},
            {"POST", "/api/recommendations", "{\"amount\":\"lots\"}"},
            {"POST", "/api/recommendations", "{\"amount\":-5}"},
            {"POST", "/api/analytics/performance", "{\"investmentCost\":\"x\"}"},
            {"GET", "/api/recommendations/preview?amount=lots", null},
            {"POST", "/api/lessons/abc/complete", null},
            {"GET", "/api/assets/GTCO/history?limit=many", null},
            {"GET", "/api/no-such-page", null},
            {"DELETE", "/api/fx", null},
        };
        var soft = new org.assertj.core.api.SoftAssertions();
        for (String[] r : requests) {
            var reply = send(r[0], r[1], r[2]);
            System.out.println("REPLY " + r[0] + " " + r[1] + " => " + reply.statusCode() + " " + reply.body());
            String shown = reply.body().replaceAll("\"path\":\"[^\"]*\"", "");
            soft.assertThat(reply.statusCode()).as(r[1]).isBetween(400, 499);
            soft.assertThat(shown).as(r[1]).doesNotContainPattern(INTERNALS);
        }
        soft.assertAll();
    }
}
