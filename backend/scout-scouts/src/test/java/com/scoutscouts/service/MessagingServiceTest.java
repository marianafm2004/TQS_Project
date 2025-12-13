package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Conversation;
import com.scoutscouts.model.Message;
import com.scoutscouts.repository.ConversationRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.MessageRepository;
import com.scoutscouts.web.dto.MessageDtos.MessageDetail;
import com.scoutscouts.web.dto.MessageDtos.SendMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessagingServiceTest {

    @Mock private MessageRepository messageRepo;
    @Mock private ConversationRepository conversationRepo;
    @Mock private AuthService authService;
    @Mock private ItemRepository itemRepo;

    @InjectMocks private MessagingService messagingService;

    private AppUser sender;
    private AppUser recipient;
    private Conversation conversation;

    @BeforeEach
    void setUp() {
        sender = new AppUser(); sender.setId(1L); sender.setFullName("Sender");
        recipient = new AppUser(); recipient.setId(2L); recipient.setFullName("Recipient");

        conversation = new Conversation();
        conversation.setId(100L);
        conversation.setOwner(sender);
        conversation.setRenter(recipient);
    }


    // EPIC5 -> Messages (KAN-124)

    @Test
    void sendMessage_ShouldCreateNewConversation_WhenNoneExists() {
        SendMessageRequest req = new SendMessageRequest(2L, null, "Hello");

        when(authService.getUserOrThrow(1L)).thenReturn(sender);
        when(authService.getUserOrThrow(2L)).thenReturn(recipient);
        
        when(conversationRepo.findByOwnerAndRenter(any(), any())).thenReturn(Optional.empty());
        when(conversationRepo.save(any(Conversation.class))).thenAnswer(i -> i.getArgument(0));
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        messagingService.sendMessage(1L, req);

        verify(conversationRepo, times(2)).save(any(Conversation.class));
        verify(messageRepo).save(any(Message.class));
    }

    @Test
    void sendMessage_ShouldUseExistingConversation_WhenAvailable() {
        SendMessageRequest req = new SendMessageRequest(2L, null, "Hello Again");

        when(authService.getUserOrThrow(1L)).thenReturn(sender);
        when(authService.getUserOrThrow(2L)).thenReturn(recipient);
        
        when(conversationRepo.findByOwnerAndRenter(sender, recipient)).thenReturn(Optional.of(conversation));
        when(conversationRepo.save(any(Conversation.class))).thenReturn(conversation); // Para o update do lastMessage
        when(messageRepo.save(any(Message.class))).thenAnswer(i -> i.getArgument(0));

        messagingService.sendMessage(1L, req);

        verify(conversationRepo, times(1)).save(conversation);
        assertThat(conversation.getLastMessagePreview()).isEqualTo("Hello Again");
    }

    @Test
    void getMessages_ShouldThrow_WhenUserIsNotParticipant() {
        Long intruderId = 99L;
        
        when(conversationRepo.findById(100L)).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> messagingService.getMessages(intruderId, 100L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void getMessages_ShouldMarkUnreadMessagesAsRead() {
        Message msg = new Message();
        msg.setId(50L);
        msg.setRead(false);
        msg.setSender(recipient); 
        msg.setConversation(conversation);

        when(conversationRepo.findById(100L)).thenReturn(Optional.of(conversation));
        when(messageRepo.findByConversationAndSenderIdNotAndReadFalse(conversation, 1L))
                .thenReturn(List.of(msg));
        when(messageRepo.findByConversationOrderBySentAtAsc(conversation))
                .thenReturn(List.of(msg));

        List<MessageDetail> result = messagingService.getMessages(1L, 100L);

        assertThat(result).hasSize(1);
        assertThat(msg.isRead()).isTrue();
        verify(messageRepo).save(msg);
    }
}