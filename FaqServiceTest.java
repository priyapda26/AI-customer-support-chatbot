package com.priya.chatbot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.priya.chatbot.entity.FaqEntry;
import com.priya.chatbot.repository.FaqRepository;
import com.priya.chatbot.service.FaqService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FaqServiceTest {

    @Mock FaqRepository faqs;

    @Test
    void returnsBestMatchingFaqFirstAndIgnoresUnrelatedOnes() {
        FaqEntry shipping = new FaqEntry("How long does shipping take?", "Standard shipping takes 3-5 business days.");
        FaqEntry returns = new FaqEntry("What is the return policy?", "Returns are accepted within 30 days.");
        FaqEntry password = new FaqEntry("How do I reset my password?", "Use the Forgot password link on the login page.");
        when(faqs.findAll()).thenReturn(List.of(shipping, returns, password));

        List<FaqEntry> result = new FaqService(faqs).findRelevant("How many days does shipping take?", 3);

        assertThat(result).containsExactly(shipping);
    }

    @Test
    void returnsNothingWhenQuestionHasNoUsefulWords() {
        assertThat(new FaqService(faqs).findRelevant("?? !!", 3)).isEmpty();
    }
}
