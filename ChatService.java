package com.priya.chatbot.service;

import com.priya.chatbot.config.LlmProperties;
import com.priya.chatbot.dto.CreateConversationRequest;
import com.priya.chatbot.dto.MessageResponse;
import com.priya.chatbot.dto.SendMessageResponse;
import com.priya.chatbot.entity.Conversation;
import com.priya.chatbot.entity.FaqEntry;
import com.priya.chatbot.entity.Message;
import com.priya.chatbot.entity.MessageRole;
import com.priya.chatbot.exception.ResourceNotFoundException;
import com.priya.chatbot.llm.ChatTurn;
import com.priya.chatbot.llm.LlmClient;
import com.priya.chatbot.repository.ConversationRepository;
import com.priya.chatbot.repository.MessageRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * Orchestrates a chat turn. This class is intentionally not @Transactional: the slow call to the
 * LLM must not hold a database transaction open, so each save commits on its own.
 */
@Service
public class ChatService {

    private static final int MAX_STORED_REPLY_LENGTH = 10000;
    private static final int MAX_TITLE_LENGTH = 60;
    private static final int FAQ_MATCHES = 3;

    private static final String BASE_PROMPT = """
            You are a friendly, professional customer support assistant.
            Answer clearly and concisely. When the FAQ below covers the question, rely on it.
            If you are not sure of a policy, price or order detail, say so and offer to connect the
            customer with a human agent. Never invent policies, order data or contact details.""";

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final FaqService faqService;
    private final LlmClient llm;
    private final LlmProperties props;

    public ChatService(ConversationRepository conversations, MessageRepository messages,
                       FaqService faqService, LlmClient llm, LlmProperties props) {
        this.conversations = conversations;
        this.messages = messages;
        this.faqService = faqService;
        this.llm = llm;
        this.props = props;
    }

    public Conversation createConversation(CreateConversationRequest request) {
        String title = request == null || request.title() == null || request.title().isBlank()
                ? Conversation.DEFAULT_TITLE
                : request.title().trim();
        return conversations.save(new Conversation(title));
    }

    public List<Conversation> listConversations() {
        return conversations.findAllByOrderByCreatedAtDesc();
    }

    public void deleteConversation(UUID id) {
        if (!conversations.existsById(id)) {
            throw new ResourceNotFoundException("Conversation not found: " + id);
        }
        conversations.deleteById(id);
    }

    public List<Message> getMessages(UUID conversationId) {
        requireConversation(conversationId);
        return messages.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    public SendMessageResponse sendMessage(UUID conversationId, String content) {
        Conversation conversation = requireConversation(conversationId);

        Message userMessage = messages.save(new Message(conversationId, MessageRole.USER, content.trim()));

        if (conversation.hasDefaultTitle()) {
            conversation.setTitle(titleFrom(content));
            conversations.save(conversation);
        }

        List<ChatTurn> history = recentHistory(conversationId);
        String reply = llm.complete(buildSystemPrompt(content), history);

        if (reply.length() > MAX_STORED_REPLY_LENGTH) {
            reply = reply.substring(0, MAX_STORED_REPLY_LENGTH);
        }
        Message assistantMessage = messages.save(new Message(conversationId, MessageRole.ASSISTANT, reply));

        return new SendMessageResponse(MessageResponse.from(userMessage), MessageResponse.from(assistantMessage));
    }

    private Conversation requireConversation(UUID id) {
        return conversations.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found: " + id));
    }

    /** Last N messages in chronological order, always starting with a customer turn. */
    private List<ChatTurn> recentHistory(UUID conversationId) {
        List<Message> recent = new ArrayList<>(messages.findByConversationIdOrderByCreatedAtDesc(
                conversationId, PageRequest.of(0, props.historyMessages())));
        Collections.reverse(recent);
        while (!recent.isEmpty() && recent.get(0).getRole() == MessageRole.ASSISTANT) {
            recent.remove(0);
        }
        return recent.stream().map(m -> new ChatTurn(m.getRole(), m.getContent())).toList();
    }

    private String buildSystemPrompt(String customerQuestion) {
        StringBuilder prompt = new StringBuilder(BASE_PROMPT);
        List<FaqEntry> relevant = faqService.findRelevant(customerQuestion, FAQ_MATCHES);
        if (!relevant.isEmpty()) {
            prompt.append("\n\nFAQ:\n");
            for (FaqEntry faq : relevant) {
                prompt.append("Q: ").append(faq.getQuestion()).append('\n')
                        .append("A: ").append(faq.getAnswer()).append("\n\n");
            }
        }
        return prompt.toString();
    }

    private String titleFrom(String content) {
        String singleLine = content.trim().replaceAll("\\s+", " ");
        return singleLine.length() <= MAX_TITLE_LENGTH
                ? singleLine
                : singleLine.substring(0, MAX_TITLE_LENGTH - 3) + "...";
    }
}
