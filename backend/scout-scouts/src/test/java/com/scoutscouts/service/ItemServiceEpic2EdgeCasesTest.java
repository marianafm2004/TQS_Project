package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.ItemDetails;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * KAN-16 Add equipment listing (category existence, required images)
 * KAN-18 Edit or remove equipment listing (item not found, ownership)
 * KAN-21 View equipment details (item not found)
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceEpic2EdgeCasesTest {

    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository itemImageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private ItemVersionRepository versionRepo;
    @Mock private AuthService authService;

    @InjectMocks private ItemService itemService;

    private AppUser owner;
    private Item existingItem;

    @BeforeEach
    void setUp() {
        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner");
        owner.setRole(UserRole.OWNER);

        existingItem = new Item();
        existingItem.setId(10L);
        existingItem.setOwner(owner);
        existingItem.setName("Existing");
        existingItem.setPricePerDay(new BigDecimal("10.00"));
        existingItem.setStatus(ItemStatus.AVAILABLE);
        existingItem.setVisible(true);
    }

    @Test
    void createItem_categoryDoesNotExist_throwsIllegalArgumentException() {
        // KAN-16
        ItemRequest req = new ItemRequest(
                "New Item", "desc", "Lisbon", "Good",
                new BigDecimal("12.00"),
                999L,
                "Nope",
                ItemStatus.AVAILABLE,
                true,
                List.of("img.jpg"),
                List.of()
        );

        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(categoryRepo.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> itemService.createItem(owner.getId(), req));

        // message can vary; keep it robust
        assertTrue(ex.getMessage().toLowerCase().contains("category"));
        verify(itemRepo, never()).save(any());
    }

    @Test
    void updateItem_itemNotFound_throwsIllegalArgumentException() {
        // KAN-18
        ItemRequest req = new ItemRequest(
                "Updated", "desc", "Porto", "Good",
                new BigDecimal("12.00"),
                null, null,
                ItemStatus.AVAILABLE,
                true,
                List.of("img.jpg"),
                List.of()
        );

        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> itemService.updateItem(owner.getId(), 999L, req));

        assertTrue(ex.getMessage().toLowerCase().contains("item"));
    }

    @Test
    void deleteItem_itemNotFound_throwsIllegalArgumentException() {
        // KAN-18
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> itemService.deleteItem(owner.getId(), 999L));

        assertTrue(ex.getMessage().toLowerCase().contains("item"));
        verify(itemRepo, never()).save(any());
    }

    @Test
    void getItem_itemNotFound_throwsIllegalArgumentException() {
        // KAN-21
        when(itemRepo.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> itemService.getItem(999L));

        assertTrue(ex.getMessage().toLowerCase().contains("item"));
    }
}
