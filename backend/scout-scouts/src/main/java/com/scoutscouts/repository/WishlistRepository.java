package com.scoutscouts.repository;

import com.scoutscouts.model.WishlistItem;
import com.scoutscouts.model.WishlistItemId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WishlistRepository extends JpaRepository<WishlistItem, WishlistItemId> {
    // Busca todos os itens favoritos de um utilizador específico (usado no Frontend)
    List<WishlistItem> findByIdRenterId(Long renterId);
}