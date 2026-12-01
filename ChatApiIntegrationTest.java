package com.priya.chatbot;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String createConversation() throws Exception {
        String json = mvc.perform(post("/api/conversations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("New conversation"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asText();
    }

    @Test
    void chatTurnIsStoredAndConversationGetsTitledFromFirstMessage() throws Exception {
        String id = createConversation();

        mvc.perform(post("/api/conversations/" + id + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Where is my order?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userMessage.role").value("USER"))
                .andExpect(jsonPath("$.assistantMessage.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.assistantMessage.content").value(containsString("Where is my order?")));

        mvc.perform(get("/api/conversations/" + id + "/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[1].role").value("ASSISTANT"));

        mvc.perform(get("/api/conversations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id=='" + id + "')].title").value("Where is my order?"));
    }

    @Test
    void rejectsBlankMessagesAndUnknownConversations() throws Exception {
        String id = createConversation();

        mvc.perform(post("/api/conversations/" + id + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/conversations/" + UUID.randomUUID() + "/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Hi\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void faqEntriesCanBeCreatedAndListed() throws Exception {
        mvc.perform(post("/api/faqs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Do you ship abroad?\",\"answer\":\"Yes, to over 40 countries.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.question").value("Do you ship abroad?"));

        mvc.perform(get("/api/faqs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.question=='Do you ship abroad?')]").exists());
    }
}
