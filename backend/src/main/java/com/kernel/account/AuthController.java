package com.kernel.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Register, sign in and sign out. Sign-in is kept in an HTTP session, which expires after 30 idle minutes. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AccountService accounts;
    private final HttpSessionSecurityContextRepository contexts;

    public AuthController(AccountService accounts, HttpSessionSecurityContextRepository contexts) {
        this.accounts = accounts;
        this.contexts = contexts;
    }

    /** Pages call this first, then send the token back in the named header on every write. */
    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountView register(@Valid @RequestBody AccountRequests.Registration in,
                                HttpServletRequest request, HttpServletResponse response) {
        UserAccount account = accounts.register(in.name(), in.email(), in.password());
        signIn(account, request, response);
        return accounts.view(account);
    }

    @PostMapping("/login")
    public AccountView login(@Valid @RequestBody AccountRequests.Login in,
                             HttpServletRequest request, HttpServletResponse response) {
        UserAccount account = accounts.login(in.email(), in.password());
        signIn(account, request, response);
        return accounts.view(account);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    private void signIn(UserAccount account, HttpServletRequest request, HttpServletResponse response) {
        request.getSession(true);
        request.changeSessionId(); // a new session id on every sign-in, so an old one cannot be reused
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                account.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole())));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
    }
}
