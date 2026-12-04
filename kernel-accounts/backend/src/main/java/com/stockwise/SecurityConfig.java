package com.stockwise;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;
@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean HttpSessionSecurityContextRepository contextRepository() { return new HttpSessionSecurityContextRepository(); }
    @Bean SecurityFilterChain security(HttpSecurity http, AccountRepository accounts, HttpSessionSecurityContextRepository repo) throws Exception {
        http.securityContext(c -> c.securityContextRepository(repo));
        http.authorizeHttpRequests(a -> a.requestMatchers("/api/health", "/api/auth/**").permitAll()
            .requestMatchers("/api/admin/**").hasRole("ADMIN").anyRequest().authenticated());
        http.exceptionHandling(e -> e.authenticationEntryPoint((req,res,ex) -> error(res,401,"Please sign in to continue."))
            .accessDeniedHandler((req,res,ex) -> error(res,403,"Access denied. Refresh the page if your session has expired.")));
        http.logout(l -> l.disable());
        http.addFilterAfter(new OncePerRequestFilter() {
            @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
                var auth=SecurityContextHolder.getContext().getAuthentication();
                if(auth!=null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                    var account=accounts.findByEmail(auth.getName());
                    if(account.isEmpty() || !account.get().enabled) {
                        SecurityContextHolder.clearContext();
                        var session=req.getSession(false); if(session!=null) session.invalidate();
                        error(res,401,"This account is unavailable."); return;
                    }
                }
                chain.doFilter(req,res);
            }
        }, SecurityContextHolderFilter.class);
        return http.build();
    }
    static void error(HttpServletResponse response,int status,String message) throws IOException {
        response.setStatus(status); response.setContentType("application/json");
        response.getWriter().write("{\"message\":\""+message+"\"}");
    }
}