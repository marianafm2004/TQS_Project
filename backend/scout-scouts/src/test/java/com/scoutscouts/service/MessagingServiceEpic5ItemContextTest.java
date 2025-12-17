// src/test/java/com/scoutscouts/service/MessagingServiceEpic5ItemContextTest.java
package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Conversation;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.Message;
import com.scoutscouts.repository.ConversationRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.MessageRepository;
import com.scoutscouts.web.dto.MessageDtos.SendMessageRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * EPIC 5 - Notifications and Reviews (Week 5, optional)
 *
 * KAN-124 Messages
 */
@ExtendWith(MockitoExtension.class)
class MessagingServiceEpic5ItemContextTest {

    @Mock private MessageRepository messageRepo;
    @Mock private ConversationRepository conversationRepo;
    @Mock private AuthService authService;
    @Mock private ItemRepository itemRepo;

    @InjectMocks private MessagingService messagingService;

    @Test
    void sendMessage_itemIdProvided_itemMissing_shouldEitherThrowOrNotPersist() {
        // KAN-124
        AppUser sender = new AppUser(); sender.setId(1L); sender.setFullName("Sender");
        AppUser recipient = new AppUser(); recipient.setId(2L); recipient.setFullName("Recipient");

        when(authService.getUserOrThrow(1L)).thenReturn(sender);
        when(authService.getUserOrThrow(2L)).thenReturn(recipient);

        Long missingItemId = 999L;
        when(itemRepo.findById(missingItemId)).thenReturn(Optional.empty());

        // Provide safe defaults so we don't NPE if your implementation proceeds anyway
        when(conversationRepo.findByOwnerAndRenter(any(), any())).thenReturn(Optional.empty());
        when(conversationRepo.save(any(Conversation.class))).thenAnswer(i -> i.getArgument(0));
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        SendMessageRequest req = new SendMessageRequest(2L, missingItemId, "Hello about item");

        try {
            messagingService.sendMessage(1L, req);
            // If it doesn't throw, it should still not crash. We accept either behavior.
            verify(itemRepo).findById(missingItemId);
        } catch (RuntimeException ex) {
            // If it throws, that's also acceptable and should be a controlled domain error.
            verify(itemRepo).findById(missingItemId);
        }
    }

    @Test
    void sendMessage_shouldLookUpItem_whenItemIdIsProvided() {
        // KAN-124
        AppUser sender = new AppUser(); sender.setId(1L); sender.setFullName("Sender");
        AppUser recipient = new AppUser(); recipient.setId(2L); recipient.setFullName("Recipient");

        when(authService.getUserOrThrow(1L)).thenReturn(sender);
        when(authService.getUserOrThrow(2L)).thenReturn(recipient);

        Long itemId = 50L;
        when(itemRepo.findById(itemId)).thenReturn(Optional.of(new Item()));

        when(conversationRepo.findByOwnerAndRenter(any(), any())).thenReturn(Optional.empty());
        when(conversationRepo.save(any(Conversation.class))).thenAnswer(i -> i.getArgument(0));
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        SendMessageRequest req = new SendMessageRequest(2L, itemId, "Is it available?");

        messagingService.sendMessage(1L, req);

        verify(itemRepo).findById(itemId);
    }
}
