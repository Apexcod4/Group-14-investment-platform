package com.kernel.account;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Ends the session of an account that was disabled or removed after it signed in, so an
 * administrator's "disable" takes effect on the next request and not when the session expires.
 * Created by {@link AccountSecurityConfig}; it must not be a Spring bean or the server would run it twice.
 */
class AccountStatusFilter extends OncePerRequestFilter {

    private final UserAccountRepository users;

    AccountStatusFilter(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            var account = users.findByEmail(auth.getName());
            if (account.isEmpty() || !account.get().isEnabled()) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                AccountSecurityConfig.writeError(response, 401, "This account is unavailable.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
