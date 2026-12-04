package com.kernel.account;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Turns the signed-in session into the user id other modules (wallet, plans) store their data under. */
@Component
public class CurrentUser {

    private final UserAccountRepository users;

    public CurrentUser(UserAccountRepository users) {
        this.users = users;
    }

    public Long id(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw AccountService.problem(HttpStatus.UNAUTHORIZED, "Please sign in to continue.");
        }
        return users.findByEmail(auth.getName())
                .orElseThrow(() -> AccountService.problem(HttpStatus.UNAUTHORIZED, "This account is unavailable."))
                .getId();
    }
}
