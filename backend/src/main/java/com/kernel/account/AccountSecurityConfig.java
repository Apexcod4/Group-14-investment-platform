package com.kernel.account;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

/**
 * Sign-in rules for the account endpoints.
 *
 * <p>Only the account routes ({@code /api/auth}, {@code /api/me}, {@code /api/risk}, {@code /api/lessons},
 * {@code /api/admin}) require a session, and writes to them need a CSRF token. Every other route,
 * such as plans, wallet and recommendations, is exactly as open as it was before accounts existed:
 * those modules do not use the signed-in user yet (see the "what is left" list in backend/README.md).
 */
@Configuration
public class AccountSecurityConfig {

    private static final RequestMatcher ACCOUNT_ROUTES = new OrRequestMatcher(
            antMatcher("/api/auth/**"),
            antMatcher("/api/me/**"),
            antMatcher("/api/me"),
            antMatcher("/api/risk/**"),
            antMatcher("/api/lessons"),
            antMatcher("/api/admin/**"));

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    HttpSessionSecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain accountSecurity(HttpSecurity http, UserAccountRepository users,
                                        HttpSessionSecurityContextRepository contexts) throws Exception {
        http.securityContext(c -> c.securityContextRepository(contexts));
        http.csrf(c -> c.ignoringRequestMatchers(new NegatedRequestMatcher(ACCOUNT_ROUTES)));
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole(UserAccount.ROLE_ADMIN)
                .requestMatchers(ACCOUNT_ROUTES).authenticated()
                .anyRequest().permitAll());
        http.exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "Please sign in to continue."))
                .accessDeniedHandler((req, res, ex) ->
                        writeError(res, 403, "Access denied. Refresh the page if your session has expired.")));
        http.logout(l -> l.disable());
        http.addFilterAfter(new AccountStatusFilter(users), SecurityContextHolderFilter.class);
        return http.build();
    }

    static void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
