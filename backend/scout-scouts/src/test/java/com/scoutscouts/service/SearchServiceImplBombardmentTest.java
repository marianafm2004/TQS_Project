package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.AdminDtos;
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

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-19 Browse equipment catalog
 * KAN-20 Filter and search equipment
 *
 * Focus: new filter combinations & boundary behaviors (no repeats with existing SearchServiceTest).
 */
@ExtendWith(MockitoExtension.class)
class SearchServiceImplBombardmentTest {

    @Mock private ItemRepository itemRepo;
    @Mock private CategoryRepository categoryRepo;
    @Mock private ItemImageRepository imageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;

    @InjectMocks private SearchService searchService;

    private Category tents;
    private Category backpacks;
    private AppUser owner;

    private Item tentLisbonCheap;
    private Item tentLisbonExpensive;
    private Item backpackPorto;

    @BeforeEach
    void setUp() {
        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner");

        tents = new Category(); tents.setId(10L); tents.setName("Tents");
        backpacks = new Category(); backpacks.setId(20L); backpacks.setName("Backpacks");

        tentLisbonCheap = new Item();
        tentLisbonCheap.setId(100L);
        tentLisbonCheap.setOwner(owner);
        tentLisbonCheap.setName("Cheap Tent");
        tentLisbonCheap.setCategory(tents);
        tentLisbonCheap.setLocation("Lisbon");
        tentLisbonCheap.setPricePerDay(new BigDecimal("10.00"));
        tentLisbonCheap.setStatus(ItemStatus.AVAILABLE);
        tentLisbonCheap.setVisible(true);

        tentLisbonExpensive = new Item();
        tentLisbonExpensive.setId(101L);
        tentLisbonExpensive.setOwner(owner);
        tentLisbonExpensive.setName("Expensive Tent");
        tentLisbonExpensive.setCategory(tents);
        tentLisbonExpensive.setLocation("Lisbon");
        tentLisbonExpensive.setPricePerDay(new BigDecimal("50.00"));
        tentLisbonExpensive.setStatus(ItemStatus.AVAILABLE);
        tentLisbonExpensive.setVisible(true);

        backpackPorto = new Item();
        backpackPorto.setId(200L);
        backpackPorto.setOwner(owner);
        backpackPorto.setName("Backpack");
        backpackPorto.setCategory(backpacks);
        backpackPorto.setLocation("Porto");
        backpackPorto.setPricePerDay(new BigDecimal("20.00"));
        backpackPorto.setStatus(ItemStatus.AVAILABLE);
        backpackPorto.setVisible(true);

        lenient().when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true)))
                .thenReturn(Collections.emptyList());
        lenient().when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());

        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
                .thenReturn(List.of(tentLisbonCheap, tentLisbonExpensive, backpackPorto));

        lenient().when(availabilityRepo.findConflictingPeriods(any(Item.class), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());
    }

    @Test
    void searchItems_minPriceOnly_filtersOutBelowMin() {
        // KAN-20
        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null,
                new BigDecimal("15.00"),  // min only
                null,
                null, null, null
        );

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(2, result.size());
        Set<String> names = new HashSet<>(result.stream().map(ItemSummary::name).toList());
        assertTrue(names.contains("Expensive Tent"));
        assertTrue(names.contains("Backpack"));
        assertFalse(names.contains("Cheap Tent"));

        verify(itemRepo).findByStatusAndVisibleTrue(ItemStatus.AVAILABLE);
    }

    @Test
    void searchItems_maxPriceOnly_filtersOutAboveMax() {
        // KAN-20
        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null,
                null,
                new BigDecimal("20.00"), // max only
                null, null, null
        );

        List<ItemSummary> result = searchService.searchItems(filters);

        assertEquals(2, result.size());
        Set<String> names = new HashSet<>(result.stream().map(ItemSummary::name).toList());
        assertTrue(names.contains("Cheap Tent"));
        assertTrue(names.contains("Backpack"));
        assertFalse(names.contains("Expensive Tent"));
    }



    @Test
    void searchItems_startDateWithoutEndDate_doesNotCrash_andDoesNotApplyConflictCheck() {
        // KAN-20
        LocalDate start = LocalDate.now().plusDays(3);

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null, null, null,
                start, null, null
        );

        List<ItemSummary> result = searchService.searchItems(filters);

        assertNotNull(result);
        // When only one date is provided, expected behavior is typically "ignore availability filter".
        // This test ensures we don't accidentally call conflict logic with null endDate.
        verify(availabilityRepo, never()).findConflictingPeriods(any(), any(), any());
    }

    @Test
    void searchItems_endDateWithoutStartDate_doesNotCrash_andDoesNotApplyConflictCheck() {
        // KAN-20
        LocalDate end = LocalDate.now().plusDays(7);

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null, null, null,
                null, end, null
        );

        List<ItemSummary> result = searchService.searchItems(filters);

        assertNotNull(result);
        verify(availabilityRepo, never()).findConflictingPeriods(any(), any(), any());
    }
}
