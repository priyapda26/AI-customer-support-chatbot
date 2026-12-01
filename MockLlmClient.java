package com.priya.chatbot.llm;

import com.priya.chatbot.entity.MessageRole;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Default provider: lets the whole app run and be tested without an API key. */
@Component
@ConditionalOnProperty(name = "app.llm.provider", havingValue = "mock", matchIfMissing = true)
public class MockLlmClient implements LlmClient {

    @Override
    public String complete(String systemPrompt, List<ChatTurn> turns) {
        String lastUserMessage = turns.stream()
                .filter(t -> t.role() == MessageRole.USER)
                .reduce((first, second) -> second)
                .map(ChatTurn::content)
                .orElse("");
        return "Demo mode: no LLM is connected, so this is a canned reply. You asked: \""
                + lastUserMessage
                + "\". Set LLM_PROVIDER=anthropic and ANTHROPIC_API_KEY to get real AI answers.";
    }
}
