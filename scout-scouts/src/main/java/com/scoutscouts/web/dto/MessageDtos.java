package com.scoutscouts.web.dto;

import java.time.Instant;

public class MessageDtos {

    public record SendMessageRequest(
            Long recipientId,
            Long itemId, // Opcional (para saber sobre que item estão a falar)
            String content
    ) {}

    public record ConversationSummary(
            Long id,
            Long otherUserId,
            String otherUserName,
            String otherUserEmail,
            Long itemId,
            String itemName,
            String lastMessage,
            Instant lastMessageAt,
            int unreadCount
    ) {}

    public record MessageDetail(
            Long id,
            Long senderId,
            String senderName,
            String content,
            Instant sentAt,
            boolean read
    ) {}
}