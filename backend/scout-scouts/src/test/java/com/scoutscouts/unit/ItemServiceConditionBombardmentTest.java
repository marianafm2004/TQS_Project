package com.scoutscouts.unit;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.ItemService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-16 Add equipment listing
 * KAN-17 Set equipment availability and price
 * KAN-18 Edit or remove equipment listing
 * KAN-19 Browse equipment catalog
 */
@ExtendWith(MockitoExtension.class)
class ItemServiceConditionBombardmentTest {

    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository itemImageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private ItemVersionRepository versionRepo;
    @Mock private AuthService authService;

    private ItemService itemService;

    private AppUser owner;
    private AppUser admin;
    private Category cat;

    // holder for createItem() -> getItem()
    private Item lastSavedItem;

    @BeforeEach
    void setUp() {
        itemService = new ItemService(itemRepo, categoryRepo, itemImageRepo, availabilityRepo, versionRepo, authService);

        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner One");
        owner.setRole(UserRole.OWNER);
        owner.setActive(true);

        admin = new AppUser();
        admin.setId(99L);
        admin.setFullName("Admin");
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);

        cat = new Category();
        cat.setId(10L);
        cat.setName("Camping");
    }


    @Test
    void test02_listAllVisible_shouldFilterVisible_sortDesc_mapAvailabilityAndMainImage() {
        Item newer = new Item();
        newer.setId(1L);
        newer.setOwner(owner);
        newer.setName("New");
        newer.setPricePerDay(BigDecimal.ONE);
        newer.setStatus(ItemStatus.AVAILABLE);
        newer.setVisible(true);
        newer.setCreatedAt(Instant.parse("2024-02-01T00:00:00Z"));

        Item older = new Item();
        older.setId(2L);
        older.setOwner(owner);
        older.setName("Old");
        older.setPricePerDay(BigDecimal.ONE);
        older.setStatus(ItemStatus.AVAILABLE);
        older.setVisible(true);
        older.setCreatedAt(Instant.parse("2024-01-01T00:00:00Z"));

        Item hidden = new Item();
        hidden.setId(3L);
        hidden.setOwner(owner);
        hidden.setName("Hidden");
        hidden.setPricePerDay(BigDecimal.ONE);
        hidden.setStatus(ItemStatus.AVAILABLE);
        hidden.setVisible(false);
        hidden.setCreatedAt(Instant.parse("2024-03-01T00:00:00Z"));

        when(itemRepo.findByStatus(ItemStatus.AVAILABLE)).thenReturn(List.of(older, hidden, newer));

        when(itemImageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(List.of());
        when(itemImageRepo.findByItemAndIsMain(eq(newer), eq(true)))
                .thenReturn(List.of(new ItemImage(newer, "main.jpg", true)));

        ItemAvailability future = new ItemAvailability(newer, LocalDate.now(), LocalDate.now().plusDays(10));
        future.setStatus(AvailabilityStatus.AVAILABLE);

        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE))).thenReturn(List.of());
        when(availabilityRepo.findByItemAndStatus(eq(newer), eq(AvailabilityStatus.AVAILABLE))).thenReturn(List.of(future));

        List<com.scoutscouts.web.dto.ItemDtos.ItemSummary> out = itemService.listAllVisible();

        assertThat(out).extracting(com.scoutscouts.web.dto.ItemDtos.ItemSummary::id).containsExactly(1L, 2L);
        assertThat(out.get(0).mainImageUrl()).isEqualTo("main.jpg");
        assertThat(out.get(0).isAvailable()).isTrue();
        assertThat(out.get(1).isAvailable()).isFalse();
    }

    @Test
    void test03_listByOwner_shouldThrowIllegalStateException_whenAuthServiceThrows_inTryBlock() {
        when(authService.getUserOrThrow(1L)).thenThrow(new RuntimeException("boom"));

        assertThatThrownBy(() -> itemService.listByOwner(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ERROR processing operation");

        verify(itemRepo, never()).findByOwnerId(anyLong());
    }

    @Test
    void test04_listByOwner_shouldFilterOutInactiveItems() {
        when(authService.getUserOrThrow(1L)).thenReturn(owner);

        Item active = new Item();
        active.setId(1L);
        active.setOwner(owner);
        active.setName("Active");
        active.setPricePerDay(BigDecimal.ONE);
        active.setStatus(ItemStatus.AVAILABLE);
        active.setVisible(true);

        Item inactive = new Item();
        inactive.setId(2L);
        inactive.setOwner(owner);
        inactive.setName("Inactive");
        inactive.setPricePerDay(BigDecimal.ONE);
        inactive.setStatus(ItemStatus.INACTIVE);
        inactive.setVisible(true);

        when(itemRepo.findByOwnerId(1L)).thenReturn(List.of(active, inactive));

        when(itemImageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(List.of());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE))).thenReturn(List.of());

        List<com.scoutscouts.web.dto.ItemDtos.ItemSummary> out = itemService.listByOwner(1L);

        assertThat(out).extracting(com.scoutscouts.web.dto.ItemDtos.ItemSummary::id).containsExactly(1L);
    }

    @Test
    void test05_getAllItemsForAdmin_shouldDeny_whenNotAdmin() {
        when(authService.getUserOrThrow(1L)).thenReturn(owner);

        assertThatThrownBy(() -> itemService.getAllItemsForAdmin(1L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Access denied: Admin only");

        verify(itemRepo, never()).findAll();
    }

    @Test
    void test06_getAllItemsForAdmin_shouldSortByOwnerName_thenCreatedAtDesc_withOverallReversed() {
        when(authService.getUserOrThrow(99L)).thenReturn(admin);

        AppUser alice = new AppUser(); alice.setId(10L); alice.setFullName("Alice");
        AppUser bob   = new AppUser(); bob.setId(11L); bob.setFullName("Bob");

        Item aOld = new Item();
        aOld.setId(1L);
        aOld.setOwner(alice);
        aOld.setCreatedAt(Instant.parse("2024-01-01T00:00:00Z"));
        aOld.setStatus(ItemStatus.AVAILABLE);
        aOld.setVisible(true);
        aOld.setPricePerDay(BigDecimal.ONE);

        Item aNew = new Item();
        aNew.setId(2L);
        aNew.setOwner(alice);
        aNew.setCreatedAt(Instant.parse("2024-02-01T00:00:00Z"));
        aNew.setStatus(ItemStatus.AVAILABLE);
        aNew.setVisible(true);
        aNew.setPricePerDay(BigDecimal.ONE);

        Item bAny = new Item();
        bAny.setId(3L);
        bAny.setOwner(bob);
        bAny.setCreatedAt(Instant.parse("2024-03-01T00:00:00Z"));
        bAny.setStatus(ItemStatus.AVAILABLE);
        bAny.setVisible(true);
        bAny.setPricePerDay(BigDecimal.ONE);

        when(itemRepo.findAll()).thenReturn(List.of(bAny, aOld, aNew));

        when(itemImageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(List.of());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE))).thenReturn(List.of());

        assertThat(itemService.getAllItemsForAdmin(99L))
                .extracting(com.scoutscouts.web.dto.ItemDtos.ItemSummary::id)
                .containsExactly(3L, 2L, 1L);
    }

    @Test
    void test07_createItem_shouldFail_whenCategoryIdProvidedButNotFound() {
        when(authService.getUserOrThrow(1L)).thenReturn(owner);

        com.scoutscouts.web.dto.ItemDtos.ItemRequest req =
                new com.scoutscouts.web.dto.ItemDtos.ItemRequest(
                        "Item",
                        "Desc",
                        "Lisbon",
                        "Good",
                        new BigDecimal("10.00"),
                        999L,
                        "Camping",
                        ItemStatus.AVAILABLE,
                        true,
                        List.of("img.jpg"),
                        List.of()
                );

        when(categoryRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.createItem(1L, req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Category not found");

        verify(itemRepo, never()).save(any(Item.class));
        verify(versionRepo, never()).save(any(ItemVersion.class));
    }

    @Test
    void test08_createItem_shouldDefaultStatusAndVisibility_andDefaultAvailability_whenNoPeriodsProvided() {
        when(authService.getUserOrThrow(1L)).thenReturn(owner);

        com.scoutscouts.web.dto.ItemDtos.ItemRequest req =
                new com.scoutscouts.web.dto.ItemDtos.ItemRequest(
                        "Item",
                        "Desc",
                        "Lisbon",
                        "Good",
                        new BigDecimal("10.00"),
                        null,
                        null,
                        null,
                        null,
                        List.of("img.jpg"),
                        null
                );

        when(itemRepo.save(any(Item.class))).thenAnswer(inv -> {
            Item saved = inv.getArgument(0);
            saved.setId(123L);
            lastSavedItem = saved;
            return saved;
        });

        when(itemRepo.findById(123L)).thenAnswer(inv -> Optional.ofNullable(lastSavedItem));
        when(itemImageRepo.findByItemOrderBySortOrderAsc(any(Item.class))).thenReturn(List.of());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE))).thenReturn(List.of());

        com.scoutscouts.web.dto.ItemDtos.ItemDetails out = itemService.createItem(1L, req);

        assertThat(out.id()).isEqualTo(123L);
        assertThat(out.status()).isEqualTo(ItemStatus.AVAILABLE);
        assertThat(out.visible()).isTrue();

        verify(versionRepo).save(any(ItemVersion.class));
        verify(itemImageRepo).save(any(ItemImage.class));
        verify(availabilityRepo).save(any(ItemAvailability.class));
    }

    @Test
    void test09_permanentDeleteItem_shouldDeleteRelatedRecords_inOrder_whenAdmin() {
        when(authService.getUserOrThrow(99L)).thenReturn(admin);

        Item item = new Item();
        item.setId(100L);
        item.setOwner(owner);

        when(itemRepo.findById(100L)).thenReturn(Optional.of(item));

        itemService.permanentDeleteItem(99L, 100L);

        InOrder inOrder = inOrder(availabilityRepo, itemImageRepo, versionRepo, itemRepo);
        inOrder.verify(availabilityRepo).deleteByItem(item);
        inOrder.verify(itemImageRepo).deleteByItem(item);
        inOrder.verify(versionRepo).deleteByItem(item);
        inOrder.verify(itemRepo).delete(item);
    }
}
