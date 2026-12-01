package com.priya.chatbot.service;

import com.priya.chatbot.dto.FaqRequest;
import com.priya.chatbot.entity.FaqEntry;
import com.priya.chatbot.exception.ResourceNotFoundException;
import com.priya.chatbot.repository.FaqRepository;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Stores FAQ entries and finds the ones most relevant to a customer question using simple
 * keyword overlap. The matches are added to the LLM prompt so answers stay grounded in company facts.
 */
@Service
public class FaqService {

    private static final Pattern NON_WORD = Pattern.compile("[^a-z0-9]+");
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "are", "you", "your", "can", "how", "what", "when", "where",
            "why", "with", "this", "that", "from", "have", "does", "was", "will", "not", "but");

    private final FaqRepository faqs;

    public FaqService(FaqRepository faqs) {
        this.faqs = faqs;
    }

    public FaqEntry create(FaqRequest request) {
        return faqs.save(new FaqEntry(request.question().trim(), request.answer().trim()));
    }

    public List<FaqEntry> list() {
        return faqs.findAllByOrderByCreatedAtAsc();
    }

    public void delete(UUID id) {
        if (!faqs.existsById(id)) {
            throw new ResourceNotFoundException("FAQ not found: " + id);
        }
        faqs.deleteById(id);
    }

    public List<FaqEntry> findRelevant(String query, int limit) {
        Set<String> queryTokens = tokenize(query);
        if (queryTokens.isEmpty()) {
            return List.of();
        }
        return faqs.findAll().stream()
                .map(faq -> new Scored(faq, score(queryTokens, faq)))
                .filter(s -> s.score() > 0)
                .sorted(Comparator.comparingInt(Scored::score).reversed())
                .limit(limit)
                .map(Scored::faq)
                .toList();
    }

    private int score(Set<String> queryTokens, FaqEntry faq) {
        Set<String> faqTokens = tokenize(faq.getQuestion() + " " + faq.getAnswer());
        int score = 0;
        for (String token : queryTokens) {
            if (faqTokens.contains(token)) {
                score++;
            }
        }
        return score;
    }

    private Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        for (String word : NON_WORD.split(text.toLowerCase(Locale.ROOT))) {
            if (word.length() > 2 && !STOP_WORDS.contains(word)) {
                tokens.add(word);
            }
        }
        return tokens;
    }

    private record Scored(FaqEntry faq, int score) {
    }
}
