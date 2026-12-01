package com.priya.chatbot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.priya.chatbot.config.LlmProperties;
import com.priya.chatbot.dto.SendMessageResponse;
import com.priya.chatbot.entity.Conversation;
import com.priya.chatbot.entity.FaqEntry;
import com.priya.chatbot.entity.Message;
import com.priya.chatbot.entity.MessageRole;
import com.priya.chatbot.exception.ResourceNotFoundException;
import com.priya.chatbot.llm.ChatTurn;
import com.priya.chatbot.llm.LlmClient;
import com.priya.chatbot.llm.LlmException;
import com.priya.chatbot.repository.ConversationRepository;
import com.priya.chatbot.repository.MessageRepository;
import com.priya.chatbot.service.ChatService;
import com.priya.chatbot.service.FaqService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock ConversationRepository conversations;
    @Mock MessageRepository messages;
    @Mock FaqService faqService;
    @Mock LlmClient llm;

    ChatService service;
    UUID conversationId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        LlmProperties props = new LlmProperties("mock", "", "http://localhost", "test-model", 1024, 30, 20);
        service = new ChatService(conversations, messages, faqService, llm, props);
    }

    @Test
    void savesBothMessagesAndSendsFaqContextAndHistoryToTheLlm() {
        when(conversations.findById(conversationId)).thenReturn(Optional.of(new Conversation("Existing chat")));
        when(messages.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));
        when(messages.findByConversationIdOrderByCreatedAtDesc(eq(conversationId), any(Pageable.class)))
                .thenReturn(List.of(new Message(conversationId, MessageRole.USER, "How long does shipping take?")));
        when(faqService.findRelevant(anyString(), eq(3)))
                .thenReturn(List.of(new FaqEntry("Shipping time", "Orders arrive in 3-5 business days.")));
        when(llm.complete(anyString(), any())).thenReturn("Usually 3-5 business days.");

        SendMessageResponse response = service.sendMessage(conversationId, "How long does shipping take?");

        assertThat(response.userMessage().role()).isEqualTo(MessageRole.USER);
        assertThat(response.assistantMessage().role()).isEqualTo(MessageRole.ASSISTANT);
        assertThat(response.assistantMessage().content()).isEqualTo("Usually 3-5 business days.");

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ChatTurn>> turns = ArgumentCaptor.forClass(List.class);
        verify(llm).complete(prompt.capture(), turns.capture());
        assertThat(prompt.getValue()).contains("3-5 business days");
        assertThat(turns.getValue()).hasSize(1);
        assertThat(turns.getValue().get(0).role()).isEqualTo(MessageRole.USER);
    }

    @Test
    void dropsLeadingAssistantTurnsFromTheHistoryWindow() {
        when(conversations.findById(conversationId)).thenReturn(Optional.of(new Conversation("Existing chat")));
        when(messages.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));
        // Newest first, as the repository returns it. Oldest in the window is an assistant turn.
        when(messages.findByConversationIdOrderByCreatedAtDesc(eq(conversationId), any(Pageable.class)))
                .thenReturn(List.of(
                        new Message(conversationId, MessageRole.USER, "second question"),
                        new Message(conversationId, MessageRole.ASSISTANT, "first answer")));
        when(llm.complete(anyString(), any())).thenReturn("ok");

        service.sendMessage(conversationId, "second question");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ChatTurn>> turns = ArgumentCaptor.forClass(List.class);
        verify(llm).complete(anyString(), turns.capture());
        assertThat(turns.getValue()).extracting(ChatTurn::content).containsExactly("second question");
    }

    @Test
    void titlesANewConversationFromTheFirstMessage() {
        Conversation fresh = new Conversation(Conversation.DEFAULT_TITLE);
        when(conversations.findById(conversationId)).thenReturn(Optional.of(fresh));
        when(messages.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));
        when(messages.findByConversationIdOrderByCreatedAtDesc(eq(conversationId), any(Pageable.class)))
                .thenReturn(List.of(new Message(conversationId, MessageRole.USER, "Where is my order?")));
        when(llm.complete(anyString(), any())).thenReturn("Let me help.");

        service.sendMessage(conversationId, "Where is my order?");

        assertThat(fresh.getTitle()).isEqualTo("Where is my order?");
    }

    @Test
    void propagatesLlmFailureAndStoresNoAssistantMessage() {
        when(conversations.findById(conversationId)).thenReturn(Optional.of(new Conversation("Existing chat")));
        when(messages.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));
        when(messages.findByConversationIdOrderByCreatedAtDesc(eq(conversationId), any(Pageable.class)))
                .thenReturn(List.of(new Message(conversationId, MessageRole.USER, "Hi")));
        when(llm.complete(anyString(), any())).thenThrow(new LlmException("timeout"));

        assertThatThrownBy(() -> service.sendMessage(conversationId, "Hi"))
                .isInstanceOf(LlmException.class);

        ArgumentCaptor<Message> saved = ArgumentCaptor.forClass(Message.class);
        verify(messages).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(MessageRole.USER);
    }

    @Test
    void rejectsUnknownConversation() {
        when(conversations.findById(conversationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendMessage(conversationId, "Hi"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
