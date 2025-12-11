package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.MessageDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class MessagingService {

    private final MessageRepository messageRepo;
    private final ConversationRepository conversationRepo;
    private final AuthService authService;
    private final ItemRepository itemRepo;

    public MessagingService(MessageRepository messageRepo, 
                            ConversationRepository conversationRepo,
                            AuthService authService,
                            ItemRepository itemRepo) {
        this.messageRepo = messageRepo;
        this.conversationRepo = conversationRepo;
        this.authService = authService;
        this.itemRepo = itemRepo;
    }

    public List<ConversationSummary> getMyConversations(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        
        List<Conversation> conversations = conversationRepo.findByOwnerOrRenterOrderByLastMessageAtDesc(user, user);
        
        return conversations.stream().map(c -> {
            AppUser otherUser = c.getOwner().getId().equals(userId) ? c.getRenter() : c.getOwner();
            int unread = messageRepo.countByConversationAndSenderNotAndReadFalse(c, user);
            
            return new ConversationSummary(
                c.getId(),
                otherUser.getId(),
                otherUser.getFullName(),
                otherUser.getEmail(),
                c.getItem() != null ? c.getItem().getId() : null,
                c.getItem() != null ? c.getItem().getName() : null,
                c.getLastMessagePreview(),
                c.getLastMessageAt(),
                unread
            );
        }).collect(Collectors.toList());
    }

    public List<MessageDetail> getMessages(Long userId, Long conversationId) {
        Conversation conv = conversationRepo.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found"));
        
        // Segurança: só participantes podem ler
        if (!conv.getOwner().getId().equals(userId) && !conv.getRenter().getId().equals(userId)) {
            throw new IllegalStateException("Access denied");
        }
        
        // Marcar como lidas
        List<Message> unreadMessages = messageRepo.findByConversationAndSenderIdNotAndReadFalse(conv, userId);
        for (Message m : unreadMessages) {
            m.setRead(true);
            m.setReadAt(Instant.now());
            messageRepo.save(m);
        }

        return messageRepo.findByConversationOrderBySentAtAsc(conv).stream()
                .map(m -> new MessageDetail(
                        m.getId(),
                        m.getSender().getId(),
                        m.getSender().getFullName(),
                        m.getBody(),
                        m.getSentAt(),
                        m.isRead()
                ))
                .collect(Collectors.toList());
    }

    public MessageDetail sendMessage(Long senderId, SendMessageRequest req) {
        AppUser sender = authService.getUserOrThrow(senderId);
        AppUser recipient = authService.getUserOrThrow(req.recipientId());
        
        Conversation conv = findOrCreateConversation(sender, recipient, req.itemId());
        
        Message msg = new Message();
        msg.setConversation(conv);
        msg.setSender(sender);
        msg.setBody(req.content());
        msg.setSentAt(Instant.now());
        msg.setRead(false);
        
        messageRepo.save(msg);
        
        // Atualizar preview da conversa
        conv.setLastMessageAt(msg.getSentAt());
        String preview = req.content().length() > 50 ? req.content().substring(0, 47) + "..." : req.content();
        conv.setLastMessagePreview(preview);
        conversationRepo.save(conv);
        
        return new MessageDetail(msg.getId(), senderId, sender.getFullName(), msg.getBody(), msg.getSentAt(), false);
    }

    private Conversation findOrCreateConversation(AppUser user1, AppUser user2, Long itemId) {
        // Tenta encontrar conversa existente (simples)
        Optional<Conversation> existing = conversationRepo.findByOwnerAndRenter(user1, user2)
                .or(() -> conversationRepo.findByOwnerAndRenter(user2, user1));
                
        if (existing.isPresent()) return existing.get();

        // Criar nova
        Conversation c = new Conversation();
        c.setOwner(user1); // Arbitrário, o iniciador fica como "owner" da thread
        c.setRenter(user2);
        
        if (itemId != null) {
            itemRepo.findById(itemId).ifPresent(c::setItem);
        }
        
        return conversationRepo.save(c);
    }
}