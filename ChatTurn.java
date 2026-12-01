package com.priya.chatbot.llm;

import com.priya.chatbot.entity.MessageRole;

/** One turn of conversation history passed to the LLM. */
public record ChatTurn(MessageRole role, String content) {
}
