package com.priya.chatbot.dto;

import com.priya.chatbot.entity.FaqEntry;
import java.time.Instant;
import java.util.UUID;

public record FaqResponse(UUID id, String question, String answer, Instant createdAt) {
    public static FaqResponse from(FaqEntry f) {
        return new FaqResponse(f.getId(), f.getQuestion(), f.getAnswer(), f.getCreatedAt());
    }
}
