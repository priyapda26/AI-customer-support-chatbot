package com.priya.chatbot.controller;

import com.priya.chatbot.dto.ConversationResponse;
import com.priya.chatbot.dto.CreateConversationRequest;
import com.priya.chatbot.dto.MessageResponse;
import com.priya.chatbot.dto.SendMessageRequest;
import com.priya.chatbot.dto.SendMessageResponse;
import com.priya.chatbot.service.ChatService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ChatService chat;

    public ConversationController(ChatService chat) {
        this.chat = chat;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationResponse create(@Valid @RequestBody(required = false) CreateConversationRequest request) {
        return ConversationResponse.from(chat.createConversation(request));
    }

    @GetMapping
    public List<ConversationResponse> list() {
        return chat.listConversations().stream().map(ConversationResponse::from).toList();
    }

    @GetMapping("/{id}/messages")
    public List<MessageResponse> messages(@PathVariable UUID id) {
        return chat.getMessages(id).stream().map(MessageResponse::from).toList();
    }

    @PostMapping("/{id}/messages")
    public SendMessageResponse send(@PathVariable UUID id, @Valid @RequestBody SendMessageRequest request) {
        return chat.sendMessage(id, request.content());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        chat.deleteConversation(id);
    }
}
