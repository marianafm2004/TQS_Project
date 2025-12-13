package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.service.MessagingService;
import com.scoutscouts.web.dto.MessageDtos.ConversationSummary;
import com.scoutscouts.web.dto.MessageDtos.MessageDetail;
import com.scoutscouts.web.dto.MessageDtos.SendMessageRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MessagingControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private MessagingService messagingService;

    private final Long myId = 1L;

    
    // EPIC5 -> Messages (KAN-124)

    @Test
    void sendMessage_ShouldReturn200AndMessageDetail() throws Exception {
        SendMessageRequest req = new SendMessageRequest(2L, null, "Hello!");
        MessageDetail detail = new MessageDetail(10L, myId, "Me", "Hello!", Instant.now(), false);

        when(messagingService.sendMessage(eq(myId), any(SendMessageRequest.class)))
                .thenReturn(detail);

        mockMvc.perform(post("/api/messages")
                .header("X-User-Id", myId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", is("Hello!")));
    }

    @Test
    void getConversations_ShouldReturnList() throws Exception {
        ConversationSummary summary = new ConversationSummary(
            100L, 2L, "Other", "mail", null, null, "Last msg", Instant.now(), 0
        );

        when(messagingService.getMyConversations(myId)).thenReturn(List.of(summary));

        mockMvc.perform(get("/api/messages/conversations")
                .header("X-User-Id", myId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].otherUserName", is("Other")));
    }

    @Test
    void getMessages_ShouldReturnList() throws Exception {
        Long convId = 100L;
        MessageDetail msg = new MessageDetail(50L, 2L, "Other", "Hi back", Instant.now(), true);

        when(messagingService.getMessages(myId, convId)).thenReturn(List.of(msg));

        mockMvc.perform(get("/api/messages/conversations/{id}", convId)
                .header("X-User-Id", myId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content", is("Hi back")));
    }
}