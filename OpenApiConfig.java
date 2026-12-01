package com.priya.chatbot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI chatbotOpenApi() {
        return new OpenAPI().info(new Info()
                .title("AI Customer Support Chatbot API")
                .version("1.0.0")
                .description("Conversations, messages and FAQ knowledge base backed by an LLM."));
    }
}
