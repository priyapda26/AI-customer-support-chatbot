package com.priya.chatbot.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.priya.chatbot.config.LlmProperties;
import com.priya.chatbot.entity.MessageRole;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Calls the Anthropic Messages API over HTTPS using Spring's RestClient. */
@Component
@ConditionalOnProperty(name = "app.llm.provider", havingValue = "anthropic")
public class AnthropicLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(AnthropicLlmClient.class);

    private final RestClient client;
    private final LlmProperties props;

    public AnthropicLlmClient(LlmProperties props) {
        if (props.apiKey() == null || props.apiKey().isBlank()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY is required when LLM_PROVIDER=anthropic");
        }
        this.props = props;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = props.timeoutSeconds() * 1000;
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);

        this.client = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader("x-api-key", props.apiKey())
                .defaultHeader("anthropic-version", "2023-06-01")
                .build();
    }

    @Override
    public String complete(String systemPrompt, List<ChatTurn> turns) {
        List<Map<String, String>> messages = turns.stream()
                .map(t -> Map.of(
                        "role", t.role() == MessageRole.USER ? "user" : "assistant",
                        "content", t.content()))
                .toList();

        Map<String, Object> body = Map.of(
                "model", props.model(),
                "max_tokens", props.maxTokens(),
                "system", systemPrompt,
                "messages", messages);

        try {
            JsonNode response = client.post()
                    .uri("/v1/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            StringBuilder text = new StringBuilder();
            if (response != null) {
                for (JsonNode block : response.path("content")) {
                    if ("text".equals(block.path("type").asText())) {
                        text.append(block.path("text").asText());
                    }
                }
            }
            if (text.toString().isBlank()) {
                throw new LlmException("The LLM returned an empty response");
            }
            return text.toString().trim();
        } catch (RestClientResponseException e) {
            log.warn("LLM provider returned HTTP {}: {}", e.getStatusCode().value(), e.getResponseBodyAsString());
            throw new LlmException("The LLM provider returned HTTP " + e.getStatusCode().value());
        } catch (ResourceAccessException e) {
            log.warn("LLM provider unreachable: {}", e.getMessage());
            throw new LlmException("Could not reach the LLM provider (timeout or network error)");
        }
    }
}
