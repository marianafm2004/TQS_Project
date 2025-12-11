package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final AppUserRepository appUserRepository;
    private final ItemRepository itemRepository;

    public WishlistService(WishlistRepository wishlistRepository, AppUserRepository appUserRepository, ItemRepository itemRepository) {
        this.wishlistRepository = wishlistRepository;
        this.appUserRepository = appUserRepository;
        this.itemRepository = itemRepository;
    }

    // --- Lógica de Adicionar (POST) ---
    public void addItemToWishlist(Long renterId, Long itemId) {
        // 1. Criar a chave composta
        WishlistItemId id = new WishlistItemId(renterId, itemId);
        
        // 2. Verificar se já existe
        if (wishlistRepository.existsById(id)) {
            // Se já existe, apenas ignora ou lança uma exceção de conflito
            return; 
        }

        // 3. Carregar as entidades AppUser e Item (essencial para JPA)
        AppUser renter = appUserRepository.findById(renterId)
                .orElseThrow(() -> new RuntimeException("Renter not found"));
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new RuntimeException("Item not found"));

        // 4. Criar e salvar o novo registro
        WishlistItem wishlistItem = new WishlistItem();
        wishlistItem.setId(id);
        wishlistItem.setRenter(renter);
        wishlistItem.setItem(item);

        wishlistRepository.save(wishlistItem);
    }

    // --- Lógica de Remover (DELETE) ---
    public void removeItemFromWishlist(Long renterId, Long itemId) {
        WishlistItemId id = new WishlistItemId(renterId, itemId);
        
        if (wishlistRepository.existsById(id)) {
            wishlistRepository.deleteById(id);
        }
    }
    
    // --- Lógica de Listar IDs (GET) ---
    public List<String> getWishlistItemIdsByRenter(Long renterId) {
        return wishlistRepository.findByIdRenterId(renterId).stream()
                .map(item -> item.getItem().getId().toString())
                .collect(Collectors.toList());
    }
}