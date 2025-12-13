package com.scoutscouts.unit;

import com.scoutscouts.web.dto.MessageDtos.ConversationSummary;
import com.scoutscouts.web.dto.MessageDtos.MessageDetail;
import com.scoutscouts.web.dto.MessageDtos.SendMessageRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class MessageDtoUnitTest {


    // EPIC5 -> Messages (KAN-124)

    @Test
    void sendMessageRequest_ShouldStoreFieldsCorrectly() {
        SendMessageRequest req = new SendMessageRequest(2L, 50L, "Olá, o item está disponível?");
        
        assertEquals(2L, req.recipientId());
        assertEquals(50L, req.itemId());
        assertEquals("Olá, o item está disponível?", req.content());
    }

    @Test
    void conversationSummary_ShouldMapFields() {
        Instant now = Instant.now();
        ConversationSummary summary = new ConversationSummary(
            1L, 
            2L, "Maria", "maria@mail.com", 
            100L, "Tenda", 
            "Olá", now, 
            1
        );

        assertEquals(1L, summary.id());
        assertEquals("Maria", summary.otherUserName());
        assertEquals("Tenda", summary.itemName());
        assertEquals(1, summary.unreadCount());
    }

    @Test
    void messageDetail_ShouldStoreMessageInfo() {
        Instant now = Instant.now();
        MessageDetail detail = new MessageDetail(
            10L, 5L, "Joao", "Texto da mensagem", now, false
        );

        assertEquals(10L, detail.id());
        assertEquals("Joao", detail.senderName());
        assertFalse(detail.read());
    }
}