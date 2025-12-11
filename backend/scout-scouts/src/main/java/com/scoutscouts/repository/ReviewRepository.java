package com.scoutscouts.repository;

import com.scoutscouts.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    // Encontrar reviews por item
    List<Review> findByItemIdOrderByCreatedAtDesc(Long itemId);
    
    // Verificar se um aluguer específico já tem review
    Optional<Review> findByRentalId(Long rentalId);
    
    // NOVO: Obter reviews para uma LISTA de Item IDs
    List<Review> findByItemIdIn(Collection<Long> itemIds);
}