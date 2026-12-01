package com.priya.chatbot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.llm")
public record LlmProperties(
        String provider,
        String apiKey,
        String baseUrl,
        String model,
        int maxTokens,
        int timeoutSeconds,
        int historyMessages
) {
}
