package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.WishlistRepository;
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
class WishlistServiceTest {

    @Mock private WishlistRepository wishlistRepo;
    @Mock private AppUserRepository userRepo;
    @Mock private ItemRepository itemRepo;

    @InjectMocks private WishlistService wishlistService;

    private Long renterId = 10L;
    private Long itemId = 100L;
    private AppUser renter;
    private Item item;

    @BeforeEach
    void setUp() {
        renter = new AppUser();
        renter.setId(renterId);

        item = new Item();
        item.setId(itemId);
    }

    // --- ADD ITEM ---

    @Test
    void addItem_ShouldSave_WhenUserAndItemExistAndNotDuplicate() {
        when(wishlistRepo.existsById(any(WishlistItemId.class))).thenReturn(false);
        when(userRepo.findById(renterId)).thenReturn(Optional.of(renter));
        when(itemRepo.findById(itemId)).thenReturn(Optional.of(item));

        wishlistService.addItemToWishlist(renterId, itemId);

        verify(wishlistRepo).save(any(WishlistItem.class));
    }

    @Test
    void addItem_ShouldDoNothing_WhenAlreadyExists() {
        when(wishlistRepo.existsById(any(WishlistItemId.class))).thenReturn(true);

        wishlistService.addItemToWishlist(renterId, itemId);

        // Se já existe, não deve tentar salvar novamente (evita duplicados/erros)
        verify(wishlistRepo, never()).save(any(WishlistItem.class));
    }

    @Test
    void addItem_ShouldThrow_WhenUserNotFound() {
        when(wishlistRepo.existsById(any())).thenReturn(false);
        when(userRepo.findById(renterId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.addItemToWishlist(renterId, itemId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Renter not found");
        
        verify(wishlistRepo, never()).save(any());
    }

    @Test
    void addItem_ShouldThrow_WhenItemNotFound() {
        when(wishlistRepo.existsById(any())).thenReturn(false);
        when(userRepo.findById(renterId)).thenReturn(Optional.of(renter));
        when(itemRepo.findById(itemId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> wishlistService.addItemToWishlist(renterId, itemId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Item not found");
        
        verify(wishlistRepo, never()).save(any());
    }

    // --- REMOVE ITEM ---

    @Test
    void removeItem_ShouldDelete_WhenExists() {
        when(wishlistRepo.existsById(any(WishlistItemId.class))).thenReturn(true);

        wishlistService.removeItemFromWishlist(renterId, itemId);

        verify(wishlistRepo).deleteById(any(WishlistItemId.class));
    }

    @Test
    void removeItem_ShouldDoNothing_WhenNotExists() {
        when(wishlistRepo.existsById(any(WishlistItemId.class))).thenReturn(false);

        wishlistService.removeItemFromWishlist(renterId, itemId);

        verify(wishlistRepo, never()).deleteById(any());
    }

    // --- GET ITEMS ---

    @Test
    void getWishlistIds_ShouldReturnListOfStrings() {
        WishlistItem wishItem = new WishlistItem();
        wishItem.setRenter(renter);
        wishItem.setItem(item);

        when(wishlistRepo.findByIdRenterId(renterId)).thenReturn(List.of(wishItem));

        List<String> results = wishlistService.getWishlistItemIdsByRenter(renterId);

        assertThat(results).hasSize(1);
        assertThat(results.get(0)).isEqualTo("100");
    }
}