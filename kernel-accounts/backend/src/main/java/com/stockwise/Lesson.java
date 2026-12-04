package com.stockwise;
import jakarta.persistence.*;
@Entity
@Table(name="lessons")
public class Lesson {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=160) public String title;
    @Column(nullable=false,length=60) public String category;
    @Column(nullable=false,length=500) public String summary;
    @Column(nullable=false,length=12000) public String content;
    public int minutes;
    public boolean published=true;
}