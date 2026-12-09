package com.kernel.account;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The learning hub, for signed-in members. Drafts are left out, and progress is each member's own. */
@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final LessonRepository lessons;
    private final CurrentUser currentUser;
    private final JdbcTemplate jdbc;

    public LessonController(LessonRepository lessons, CurrentUser currentUser, JdbcTemplate jdbc) {
        this.lessons = lessons;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<Lesson> published() {
        return lessons.findByPublishedTrueOrderByIdAsc();
    }

    /** The ids of the published lessons the signed-in member has finished. */
    @GetMapping("/completed")
    public List<Long> completed(Authentication auth) {
        return completedIds(currentUser.id(auth));
    }

    /** Marks a published lesson as finished. Doing it twice is harmless. Answers with the member's finished ids. */
    @PostMapping("/{id}/complete")
    public List<Long> complete(Authentication auth, @PathVariable Long id) {
        Long userId = currentUser.id(auth);
        Integer found = jdbc.queryForObject("select count(*) from lessons where id = ? and published = true", Integer.class, id);
        if (found == null || found == 0) {
            throw AccountService.problem(HttpStatus.NOT_FOUND, "That lesson does not exist.");
        }
        try {
            jdbc.update("insert into lesson_progress (user_id, lesson_id, completed_at) values (?, ?, ?)",
                    userId, id, LocalDateTime.now(ZoneOffset.UTC));
        } catch (DuplicateKeyException alreadyDone) {
            // Finished before: nothing to change.
        }
        return completedIds(userId);
    }

    private List<Long> completedIds(Long userId) {
        return jdbc.queryForList(
                "select p.lesson_id from lesson_progress p join lessons l on l.id = p.lesson_id "
                        + "where p.user_id = ? and l.published = true order by p.lesson_id",
                Long.class, userId);
    }
}
