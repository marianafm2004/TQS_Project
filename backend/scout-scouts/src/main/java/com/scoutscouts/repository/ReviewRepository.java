package com.scoutscouts.repository;

import com.scoutscouts.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    // Encontrar reviews por item (existente)
    List<Review> findByItemIdOrderByCreatedAtDesc(Long itemId);
    
    // Verificar se um aluguer específico já tem review (existente)
    Optional<Review> findByRentalId(Long rentalId);
    
    // NOVO: Obter reviews para uma LISTA de Item IDs (existente)
    List<Review> findByItemIdIn(Collection<Long> itemIds);

    // NOVO: Obter todas as reviews deixadas por um utilizador específico (para MyReviewsPage)
    List<Review> findByRenterIdOrderByCreatedAtDesc(Long renterId); // Corrigido para usar RenterId

    // NOVO: Obter review por Item ID E Renter ID (para ItemDetailPage - 'Minha Review')
    Optional<Review> findByItemIdAndRenterId(Long itemId, Long renterId);
}