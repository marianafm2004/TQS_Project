package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemImageRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.CategoryRepository;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository imageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;

    @InjectMocks
    private SearchService searchService;

    private Item itemLisbonTent;
    private Item itemPortoBackpack;
    private Category tents;
    private Category backpacks;
    private AppUser owner;

    @BeforeEach
    void setUp() {
        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner");

        tents = new Category();
        tents.setId(10L);
        tents.setName("Tents");

        backpacks = new Category();
        backpacks.setId(20L);
        backpacks.setName("Backpacks");

        itemLisbonTent = new Item();
        itemLisbonTent.setId(100L);
        itemLisbonTent.setOwner(owner);
        itemLisbonTent.setName("Family Tent");
        itemLisbonTent.setCategory(tents);
        itemLisbonTent.setLocation("Lisbon");
        itemLisbonTent.setPricePerDay(new BigDecimal("20.00"));
        itemLisbonTent.setStatus(ItemStatus.AVAILABLE);
        itemLisbonTent.setVisible(true);

        itemPortoBackpack = new Item();
        itemPortoBackpack.setId(200L);
        itemPortoBackpack.setOwner(owner);
        itemPortoBackpack.setName("Hiking Backpack");
        itemPortoBackpack.setCategory(backpacks);
        itemPortoBackpack.setLocation("Porto");
        itemPortoBackpack.setPricePerDay(new BigDecimal("15.00"));
        itemPortoBackpack.setStatus(ItemStatus.AVAILABLE);
        itemPortoBackpack.setVisible(true);

        // Default stubs: no conflicting periods, no images, simple availability
        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true)))
            .thenReturn(Collections.emptyList());

        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
            .thenReturn(Collections.emptyList());
    }

    @Test
    void searchItems_noFilters_returnsAllAvailableVisible() {
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
            .thenReturn(List.of(itemLisbonTent, itemPortoBackpack));

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null, null, null, null, null, null);

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(2, result.size());
        Set<Long> ids = Set.of(result.get(0).id(), result.get(1).id());
        assertTrue(ids.contains(100L));
        assertTrue(ids.contains(200L));
    }

    @Test
    void searchItems_filterByCategory_returnsOnlyMatchingCategory() {
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
            .thenReturn(List.of(itemLisbonTent, itemPortoBackpack));

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                tents.getId(), null, null, null, null, null, null);

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(1, result.size());
        ItemSummary summary = result.get(0);
        assertEquals("Family Tent", summary.name());
        assertEquals("Tents", summary.category());
    }

    @Test
    void searchItems_filterByLocation_isCaseInsensitive() {
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
            .thenReturn(List.of(itemLisbonTent, itemPortoBackpack));

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, "lis", null, null, null, null, null);

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(1, result.size());
        assertEquals("Family Tent", result.get(0).name());
        assertEquals("Lisbon", result.get(0).location());
    }

    @Test
    void searchItems_filterByPriceRange_respectsMinAndMax() {
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
            .thenReturn(List.of(itemLisbonTent, itemPortoBackpack));

        // min 18, max 30 -> only tent (20.00) should remain
        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null,
                null,
                new BigDecimal("18.00"),
                new BigDecimal("30.00"),
                null,
                null,
                null);

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(1, result.size());
        ItemSummary summary = result.get(0);
        assertEquals("Family Tent", summary.name());
        assertEquals(new BigDecimal("20.00"), summary.pricePerDay());
    }

    @Test
    void searchItems_filterByAvailability_excludesItemsWithConflicts() {
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
            .thenReturn(List.of(itemLisbonTent, itemPortoBackpack));

        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(5);

        // Lisbon tent has conflicting period, backpack does not
        when(availabilityRepo.findConflictingPeriods(eq(itemLisbonTent), any(), any()))
            .thenReturn(List.of(new ItemAvailability()));
        when(availabilityRepo.findConflictingPeriods(eq(itemPortoBackpack), any(), any()))
            .thenReturn(Collections.emptyList());

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null,
                null,
                null,
                null,
                start,
                end,
                null);

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(1, result.size());
        assertEquals("Hiking Backpack", result.get(0).name());
    }
}