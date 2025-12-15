package com.scoutscouts.unit;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.ItemService;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-18 Edit or remove equipment listing (ownership/authorization around item mutations)
 * KAN-19 Browse equipment catalog (listAllVisible behavior)
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceUnitTest {

    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository itemImageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private ItemVersionRepository versionRepo;
    @Mock private AuthService authService;

    @InjectMocks
    private ItemService itemService;

    private AppUser owner;
    private AppUser admin;
    private AppUser renter;
    private Item item1;
    private Item item2;

    @BeforeEach
    void setUp() {
        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner One");
        owner.setRole(UserRole.OWNER);

        admin = new AppUser();
        admin.setId(99L);
        admin.setFullName("Admin");
        admin.setRole(UserRole.ADMIN);

        renter = new AppUser();
        renter.setId(2L);
        renter.setFullName("Renter");
        renter.setRole(UserRole.RENTER);

        item1 = new Item();
        item1.setId(100L);
        item1.setOwner(owner);
        item1.setName("Visible Item A");
        item1.setPricePerDay(new BigDecimal("10.00"));
        item1.setStatus(ItemStatus.AVAILABLE);
        item1.setVisible(true);
        item1.setCreatedAt(Instant.parse("2024-01-02T00:00:00Z"));

        item2 = new Item();
        item2.setId(200L);
        item2.setOwner(owner);
        item2.setName("Visible Item B");
        item2.setPricePerDay(new BigDecimal("15.00"));
        item2.setStatus(ItemStatus.AVAILABLE);
        item2.setVisible(true);
        item2.setCreatedAt(Instant.parse("2024-01-01T00:00:00Z"));

        lenient().when(itemImageRepo.findByItemAndIsMain(any(Item.class), eq(true)))
                .thenReturn(Collections.emptyList());
        lenient().when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());
    }

    @Test
    void listAllVisible_returnsOnlyVisibleAvailableItems_sortedByCreatedAtDesc() {
        Item hidden = new Item();
        hidden.setId(300L);
        hidden.setOwner(owner);
        hidden.setName("Hidden");
        hidden.setPricePerDay(new BigDecimal("8.00"));
        hidden.setStatus(ItemStatus.AVAILABLE);
        hidden.setVisible(false);
        hidden.setCreatedAt(Instant.parse("2024-01-03T00:00:00Z"));

        when(itemRepo.findByStatus(ItemStatus.AVAILABLE))
                .thenReturn(Arrays.asList(item2, hidden, item1));

        List<ItemSummary> summaries = itemService.listAllVisible();

        assertEquals(2, summaries.size());
        assertEquals(item1.getId(), summaries.get(0).id());
        assertEquals(item2.getId(), summaries.get(1).id());
    }

    @Test
    void listAllVisible_whenNoAvailableItems_returnsEmpty() {
        when(itemRepo.findByStatus(ItemStatus.AVAILABLE)).thenReturn(Collections.emptyList());

        List<ItemSummary> summaries = itemService.listAllVisible();

        assertNotNull(summaries);
        assertTrue(summaries.isEmpty());
    }

    @Test
    void listByOwner_returnsOnlyOwnerItems() {
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findByOwner(owner)).thenReturn(Arrays.asList(item1, item2));

        List<ItemSummary> summaries = itemService.listByOwner(owner.getId());

        assertEquals(2, summaries.size());
        Set<Long> ids = Set.of(summaries.get(0).id(), summaries.get(1).id());
        assertTrue(ids.contains(item1.getId()));
        assertTrue(ids.contains(item2.getId()));
    }

    @Test
    void isItemOwner_returnsTrueForOwner_andFalseForOtherUser() {
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        assertTrue(itemService.isItemOwner(item1.getId(), owner.getId()));
        assertFalse(itemService.isItemOwner(item1.getId(), renter.getId()));
    }

    @Test
    void getItemStatus_returnsEnumName() {
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        String status = itemService.getItemStatus(item1.getId());

        assertEquals(ItemStatus.AVAILABLE.name(), status);
    }

    @Test
    void getItemStatus_itemNotFound_throwsException() {
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> itemService.getItemStatus(item1.getId()));
    }

    @Test
    void updateItemStatus_ownerCanUpdateStatus() {
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        itemService.updateItemStatus(item1.getId(), "INACTIVE", owner.getId());

        assertEquals(ItemStatus.INACTIVE, item1.getStatus());
        verify(itemRepo).save(item1);
        verify(versionRepo).save(any(ItemVersion.class));
    }

    @Test
    void updateItemStatus_adminCanUpdateAnyItem() {
        when(authService.getUserOrThrow(admin.getId())).thenReturn(admin);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        itemService.updateItemStatus(item1.getId(), "OCCUPIED", admin.getId());

        assertEquals(ItemStatus.OCCUPIED, item1.getStatus());
        verify(itemRepo).save(item1);
        verify(versionRepo).save(any(ItemVersion.class));
    }

    @Test
    void updateItemStatus_unauthorizedUser_throwsException() {
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                itemService.updateItemStatus(item1.getId(), "INACTIVE", renter.getId())
        );

        assertEquals("Not authorized to update item status", ex.getMessage());
        verify(itemRepo, never()).save(any(Item.class));
        verify(versionRepo, never()).save(any(ItemVersion.class));
    }

    @Test
    void updateItemStatus_invalidStatus_throwsIllegalArgumentException() {
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.of(item1));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                itemService.updateItemStatus(item1.getId(), "INVALID_STATUS", owner.getId())
        );

        assertTrue(ex.getMessage().contains("Invalid status"));
        verify(itemRepo, never()).save(any(Item.class));
        verify(versionRepo, never()).save(any(ItemVersion.class));
    }

    @Test
    void updateItemStatus_itemNotFound_throwsException() {
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);
        when(itemRepo.findById(item1.getId())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                itemService.updateItemStatus(item1.getId(), "INACTIVE", owner.getId())
        );

        verify(itemRepo, never()).save(any());
        verify(versionRepo, never()).save(any());
    }
}
