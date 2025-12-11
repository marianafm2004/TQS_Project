package com.scoutscouts.repository;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Conversation;
import com.scoutscouts.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationOrderBySentAtAsc(Conversation conversation);
    
    // Contar mensagens não lidas
    int countByConversationAndSenderNotAndReadFalse(Conversation conversation, AppUser user);
    
    // Encontrar mensagens não lidas (para marcar como lidas)
    List<Message> findByConversationAndSenderIdNotAndReadFalse(Conversation conversation, Long userId);
}