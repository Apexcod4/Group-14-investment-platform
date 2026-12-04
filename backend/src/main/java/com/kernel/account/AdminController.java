package com.kernel.account;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Administrator tools: member access and learning content. The security config limits this to ADMIN. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AccountService accounts;
    private final LessonRepository lessons;

    public AdminController(AccountService accounts, LessonRepository lessons) {
        this.accounts = accounts;
        this.lessons = lessons;
    }

    @GetMapping("/users")
    public List<AccountView> users() {
        return accounts.everyone();
    }

    @PatchMapping("/users/{id}")
    public AccountView setStatus(Authentication auth, @PathVariable Long id,
                                 @Valid @RequestBody AccountRequests.StatusChange in) {
        return accounts.view(accounts.setEnabled(auth.getName(), id, in.enabled()));
    }

    @GetMapping("/lessons")
    public List<Lesson> allLessons() {
        return lessons.findAll();
    }

    @PostMapping("/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public Lesson create(@Valid @RequestBody AccountRequests.LessonInput in) {
        return lessons.save(new Lesson(in.title().strip(), in.category().strip(), in.summary().strip(),
                in.content().strip(), in.minutes(), in.published()));
    }

    @PutMapping("/lessons/{id}")
    public Lesson edit(@PathVariable Long id, @Valid @RequestBody AccountRequests.LessonInput in) {
        Lesson lesson = lessons.findById(id)
                .orElseThrow(() -> AccountService.problem(HttpStatus.NOT_FOUND, "Lesson not found."));
        lesson.edit(in.title().strip(), in.category().strip(), in.summary().strip(),
                in.content().strip(), in.minutes(), in.published());
        return lessons.save(lesson);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        Lesson lesson = lessons.findById(id)
                .orElseThrow(() -> AccountService.problem(HttpStatus.NOT_FOUND, "Lesson not found."));
        lessons.delete(lesson);
    }
}
