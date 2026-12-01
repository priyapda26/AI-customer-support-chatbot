package com.priya.chatbot.repository;

import com.priya.chatbot.entity.Conversation;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

    List<Conversation> findAllByOrderByCreatedAtDesc();
}
