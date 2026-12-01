package com.priya.chatbot.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "faq_entries")
public class FaqEntry {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, length = 255)
    private String question;

    @Column(nullable = false, length = 4000)
    private String answer;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FaqEntry() {
    }

    public FaqEntry(String question, String answer) {
        this.question = question;
        this.answer = answer;
    }

    public UUID getId() { return id; }
    public String getQuestion() { return question; }
    public String getAnswer() { return answer; }
    public Instant getCreatedAt() { return createdAt; }
}
