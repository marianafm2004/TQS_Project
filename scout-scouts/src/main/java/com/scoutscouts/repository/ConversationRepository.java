package com.scoutscouts.repository;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    // Encontrar conversas onde sou Owner OU Renter, ordenadas por data
    List<Conversation> findByOwnerOrRenterOrderByLastMessageAtDesc(AppUser owner, AppUser renter);
    
    // Verificar se já existe conversa entre duas pessoas (para não criar duplicados)
    Optional<Conversation> findByOwnerAndRenter(AppUser owner, AppUser renter);
}