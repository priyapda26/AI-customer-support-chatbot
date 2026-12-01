package com.priya.chatbot.dto;

public record SendMessageResponse(MessageResponse userMessage, MessageResponse assistantMessage) {
}
