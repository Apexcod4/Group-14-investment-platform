package com.kernel.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A short learning-hub article. Drafts ({@code published = false}) are visible to admins only. */
@Entity
@Table(name = "lessons")
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, length = 12000)
    private String content;

    @Column(nullable = false)
    private int minutes;

    @Column(nullable = false)
    private boolean published = true;

    protected Lesson() {} // required by JPA

    public Lesson(String title, String category, String summary, String content, int minutes, boolean published) {
        edit(title, category, summary, content, minutes, published);
    }

    public void edit(String title, String category, String summary, String content, int minutes, boolean published) {
        this.title = title;
        this.category = category;
        this.summary = summary;
        this.content = content;
        this.minutes = minutes;
        this.published = published;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getSummary() { return summary; }
    public String getContent() { return content; }
    public int getMinutes() { return minutes; }
    public boolean isPublished() { return published; }
}
