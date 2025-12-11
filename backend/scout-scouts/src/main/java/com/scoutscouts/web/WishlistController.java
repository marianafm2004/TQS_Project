package com.scoutscouts.web;

import com.scoutscouts.service.WishlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    // Rota GET: Usado para carregar a wishlist inicial
    // Mapeia para: GET /api/wishlist/{renterId}
    @GetMapping("/{renterId}")
    public ResponseEntity<List<String>> getWishlistIds(@PathVariable Long renterId) {
        // Assume que o Service trata o caso de renterId não existir, devolvendo lista vazia ou lançando exceção
        List<String> itemIds = wishlistService.getWishlistItemIdsByRenter(renterId);
        return ResponseEntity.ok(itemIds);
    }
    
    // Rota POST: Usado para adicionar um item
    // Mapeia para: POST /api/wishlist/{renterId}/{itemId}
    @PostMapping("/{renterId}/{itemId}")
    public ResponseEntity<Void> addItem(@PathVariable Long renterId, @PathVariable Long itemId) {
        try {
            wishlistService.addItemToWishlist(renterId, itemId);
            return ResponseEntity.status(HttpStatus.CREATED).build();
        } catch (RuntimeException e) {
            // Se o item/renter não for encontrado (404) ou já existir (409)
            if (e.getMessage().contains("not found")) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
            }
            if (e.getMessage().contains("already exists")) {
                 throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to add item to wishlist.");
        }
    }

    // Rota DELETE: Usado para remover um item
    // Mapeia para: DELETE /api/wishlist/{renterId}/{itemId}
    @DeleteMapping("/{renterId}/{itemId}")
    public ResponseEntity<Void> removeItem(@PathVariable Long renterId, @PathVariable Long itemId) {
        try {
            wishlistService.removeItemFromWishlist(renterId, itemId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            // Trata item não encontrado ou erro de base de dados
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Failed to remove item from wishlist.");
        }
    }
}