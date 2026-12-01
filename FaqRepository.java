package com.priya.chatbot.repository;

import com.priya.chatbot.entity.FaqEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaqRepository extends JpaRepository<FaqEntry, UUID> {

    List<FaqEntry> findAllByOrderByCreatedAtAsc();

    boolean existsByQuestionIgnoreCase(String question);
}
