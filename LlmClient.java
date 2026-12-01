package com.priya.chatbot.llm;

import java.util.List;

/** Abstraction over the LLM provider so the chat logic stays provider-agnostic and testable. */
public interface LlmClient {

    String complete(String systemPrompt, List<ChatTurn> turns);
}
