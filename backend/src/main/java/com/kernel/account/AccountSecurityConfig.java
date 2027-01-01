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
 * <p>The account routes ({@code /api/auth}, {@code /api/me}, {@code /api/risk}, {@code /api/lessons},
 * {@code /api/admin}) plus the wallet, plans, portfolios and full recommendations require a session, and writes to
 * them need a CSRF token. Assets, the guest recommendation preview and analytics stay open: they hold no member data.
 */
@Configuration
public class AccountSecurityConfig {

    private static final RequestMatcher ACCOUNT_ROUTES = new OrRequestMatcher(
            antMatcher("/api/auth/**"),
            antMatcher("/api/me/**"),
            antMatcher("/api/me"),
            antMatcher("/api/risk/**"),
            antMatcher("/api/lessons/**"),
            antMatcher("/api/admin/**"),
            antMatcher("/api/wallet/**"),
            antMatcher("/api/plans/**"),
            antMatcher("/api/portfolios/**"),
            antMatcher("/api/portfolios"),
            antMatcher("/api/recommendations")); // not .../preview: visitors use that one, and it never calls the paid AI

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
