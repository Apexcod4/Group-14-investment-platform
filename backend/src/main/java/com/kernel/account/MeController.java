package com.kernel.account;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in member's own profile, goals and risk quiz. */
@RestController
@RequestMapping("/api")
public class MeController {

    private final AccountService accounts;

    public MeController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/me")
    public AccountView me(Authentication auth) {
        return accounts.view(accounts.current(auth.getName()));
    }

    @PutMapping("/me/profile")
    public AccountView profile(Authentication auth, @Valid @RequestBody AccountRequests.ProfileUpdate in) {
        return accounts.view(accounts.updateProfile(auth.getName(), in));
    }

    @PutMapping("/me/goals")
    public AccountView goals(Authentication auth, @Valid @RequestBody AccountRequests.GoalsUpdate in) {
        return accounts.view(accounts.updateGoals(auth.getName(), in));
    }

    @GetMapping("/risk/questions")
    public List<RiskQuiz.Question> questions() {
        return RiskQuiz.questions();
    }

    @PostMapping("/me/risk")
    public AccountView risk(Authentication auth, @Valid @RequestBody AccountRequests.RiskAnswers in) {
        accounts.recordRisk(auth.getName(), in.answers());
        return accounts.view(accounts.current(auth.getName()));
    }
}
