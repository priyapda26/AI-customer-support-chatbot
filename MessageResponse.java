package com.priya.chatbot.dto;

import com.priya.chatbot.entity.Message;
import com.priya.chatbot.entity.MessageRole;
import java.time.Instant;
import java.util.UUID;

public record MessageResponse(UUID id, MessageRole role, String content, Instant createdAt) {
    public static MessageResponse from(Message m) {
        return new MessageResponse(m.getId(), m.getRole(), m.getContent(), m.getCreatedAt());
    }
}
