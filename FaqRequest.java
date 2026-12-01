package com.priya.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FaqRequest(
        @NotBlank @Size(max = 255) String question,
        @NotBlank @Size(max = 4000) String answer) {
}
