package com.kernel.account;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The learning hub, for signed-in members. Drafts are left out. */
@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final LessonRepository lessons;

    public LessonController(LessonRepository lessons) {
        this.lessons = lessons;
    }

    @GetMapping
    public List<Lesson> published() {
        return lessons.findByPublishedTrueOrderByIdAsc();
    }
}
