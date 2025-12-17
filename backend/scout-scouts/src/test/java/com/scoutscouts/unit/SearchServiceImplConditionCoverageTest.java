package com.scoutscouts.unit;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemImageRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.service.SearchServiceImpl;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-19 Browse equipment catalog
 * KAN-20 Filter and search equipment
 */
@ExtendWith(MockitoExtension.class)
class SearchServiceImplConditionCoverageTest {

    @Mock private ItemRepository itemRepo;
    @Mock private ItemImageRepository imageRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;

    private SearchServiceImpl service;

    private AppUser owner;
    private Category tents;
    private Category backpacks;

    private Item itemA;
    private Item itemB;
    private Item itemC;
    private Item itemNoPrice;
    private Item itemNoCategory;

    @BeforeEach
    void setUp() {
        service = new SearchServiceImpl(itemRepo, imageRepo, availabilityRepo);

        owner = new AppUser();
        owner.setId(1L);
        owner.setFullName("Owner");

        tents = new Category();
        tents.setId(10L);
        tents.setName("Tents");

        backpacks = new Category();
        backpacks.setId(20L);
        backpacks.setName("Backpacks");

        itemA = baseItem(100L, "Alpha Tent", "Great for camping", "Lisbon", new BigDecimal("20.00"), tents,
                Instant.parse("2024-01-10T00:00:00Z"), BigDecimal.valueOf(4.8), 10, true);

        itemB = baseItem(200L, "Bravo Tent", "Basic tent", "Porto", new BigDecimal("15.00"), tents,
                Instant.parse("2024-01-05T00:00:00Z"), null, 0, true);

        itemC = baseItem(300L, "Charlie Backpack", "Hike pack", "Coimbra", new BigDecimal("30.00"), backpacks,
                Instant.parse("2024-01-08T00:00:00Z"), BigDecimal.valueOf(4.8), 1, true);

        itemNoPrice = baseItem(400L, "NoPrice", "N/A", "Lisbon", null, tents,
                Instant.parse("2024-01-09T00:00:00Z"), BigDecimal.ZERO, 0, true);

        itemNoCategory = baseItem(500L, "NoCategory", "Desc", "Lisbon", new BigDecimal("12.00"), null,
                Instant.parse("2024-01-07T00:00:00Z"), BigDecimal.ZERO, 0, true);
    }

    @Test
    void searchItems_noFilters_excludesNullPrice_sortsByCreatedAtDesc_mapsImageAvailabilityAndNullRating() {
        // (1) KAN-19 / KAN-20
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
                .thenReturn(List.of(itemB, itemA, itemC, itemNoPrice, itemNoCategory));

        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(Collections.emptyList());
        when(imageRepo.findByItemAndIsMain(eq(itemA), eq(true))).thenReturn(List.of(img(itemA, "a.jpg", true)));

        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());
        when(availabilityRepo.findByItemAndStatus(eq(itemA), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(List.of(av(itemA, LocalDate.now().minusDays(1), LocalDate.now()))); // end==today => available
        when(availabilityRepo.findByItemAndStatus(eq(itemB), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(List.of(av(itemB, LocalDate.now().minusDays(10), LocalDate.now().minusDays(1)))); // past => unavailable

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null, null, null, null, null, null
        );

        List<ItemSummary> out = service.searchItems(filters);

        // itemNoPrice excluded (price == null)
        assertThat(out).extracting(ItemSummary::id)
                .containsExactly(itemA.getId(), itemC.getId(), itemNoCategory.getId(), itemB.getId());

        ItemSummary first = out.get(0);
        assertThat(first.id()).isEqualTo(itemA.getId());
        assertThat(first.mainImageUrl()).isEqualTo("a.jpg");
        assertThat(first.isAvailable()).isTrue();

        ItemSummary last = out.get(out.size() - 1);
        assertThat(last.id()).isEqualTo(itemB.getId());
        assertThat(last.avgRating()).isEqualTo(0.0);
        assertThat(last.mainImageUrl()).isNull();
        assertThat(last.isAvailable()).isFalse();
    }

    @Test
    void searchItems_filtersAllDimensions_includingSearchTermAndConflicts() {
        // (2) KAN-20
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
                .thenReturn(List.of(itemA, itemB, itemC, itemNoCategory));

        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(5);

        // IMPORTANT: make itemA reach availability filter so this stub is USED.
        when(availabilityRepo.findConflictingPeriods(any(Item.class), eq(start), eq(end)))
                .thenReturn(Collections.emptyList());
        when(availabilityRepo.findConflictingPeriods(eq(itemA), eq(start), eq(end)))
                .thenReturn(List.of(new ItemAvailability())); // conflict => excluded

        // Mapping defaults (survivors are mapped)
        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(Collections.emptyList());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null,               // categoryId null => itemA can reach availability filter
                null,               // location null => itemA can reach availability filter
                new BigDecimal("10"), // price min
                new BigDecimal("40"), // price max
                start,
                end,
                "hike"              // searchTerm matches itemC only
        );

        List<ItemSummary> out = service.searchItems(filters);

        assertThat(out).hasSize(1);
        assertThat(out.get(0).id()).isEqualTo(itemC.getId());
    }

    @Test
    void searchItems_availabilityInvalidRange_endBeforeStart_excludesEverything() {
        // (3) KAN-20
        when(itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE))
                .thenReturn(List.of(itemA, itemB));

        LocalDate start = LocalDate.now().plusDays(5);
        LocalDate end = LocalDate.now().plusDays(2); // invalid

        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                null, null, null, null, start, end, null
        );

        List<ItemSummary> out = service.searchItems(filters);

        assertThat(out).isEmpty();
        verify(availabilityRepo, never()).findConflictingPeriods(any(), any(), any());
        verify(imageRepo, never()).findByItemAndIsMain(any(), anyBoolean());
        verify(availabilityRepo, never()).findByItemAndStatus(any(), any());
    }

    @Test
    void getItemsByLocation_nullOrBlank_returnsEmpty() {
        // (4) KAN-19
        assertThat(service.getItemsByLocation(null)).isEmpty();
        assertThat(service.getItemsByLocation("   ")).isEmpty();
        verify(itemRepo, never()).findAll();
    }

    @Test
    void getItemsByCategory_filtersNullCategoryAndNonVisibleOrNonAvailable() {
        // (5) KAN-19
        Item invisible = baseItem(700L, "Invisible", "x", "Lisbon", new BigDecimal("9.00"), tents,
                Instant.parse("2024-01-12T00:00:00Z"), BigDecimal.ZERO, 0, false);

        Item notAvailable = baseItem(800L, "Inactive", "x", "Lisbon", new BigDecimal("9.00"), tents,
                Instant.parse("2024-01-13T00:00:00Z"), BigDecimal.ZERO, 0, true);
        notAvailable.setStatus(ItemStatus.INACTIVE);

        when(itemRepo.findAll()).thenReturn(List.of(itemNoCategory, invisible, notAvailable, itemA, itemB));

        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(Collections.emptyList());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());

        List<ItemSummary> out = service.getItemsByCategory(tents.getId());

        assertThat(out).extracting(ItemSummary::id).containsExactly(itemA.getId(), itemB.getId());
    }

    @Test
    void getFeaturedItems_sortsByRatingThenRecency_capsAt50() {
        // (6) KAN-19
        List<Item> many = new ArrayList<>();
        AtomicLong id = new AtomicLong(1);

        for (int i = 0; i < 60; i++) {
            many.add(baseItem(id.getAndIncrement(), "I" + i, "d", "Lisbon",
                    BigDecimal.ONE, tents,
                    Instant.parse("2024-03-01T00:00:00Z").minusSeconds(i),
                    BigDecimal.valueOf(3.0), 0, true));
        }

        Item topNewer = baseItem(1000L, "TopNewer", "d", "Lisbon", BigDecimal.ONE, tents,
                Instant.parse("2024-02-01T00:00:00Z"), BigDecimal.valueOf(5.0), 0, true);
        Item topOlder = baseItem(1001L, "TopOlder", "d", "Lisbon", BigDecimal.ONE, tents,
                Instant.parse("2024-01-01T00:00:00Z"), BigDecimal.valueOf(5.0), 0, true);

        many.add(topOlder);
        many.add(topNewer);

        when(itemRepo.findAll()).thenReturn(many);

        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(Collections.emptyList());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());

        List<ItemSummary> out = service.getFeaturedItems(999);

        assertThat(out).hasSize(50);
        assertThat(out.get(0).id()).isEqualTo(topNewer.getId());
        assertThat(out.get(1).id()).isEqualTo(topOlder.getId());
    }

    @Test
    void getRecentItems_capsAt100_andNewestIdIsFirst() {
        // (7) KAN-19
        Item newest = baseItem(9000L, "Newest", "d", "Lisbon", BigDecimal.ONE, tents,
                Instant.parse("2024-04-01T00:00:00Z"), BigDecimal.ONE, 0, true);

        Item oldest = baseItem(9001L, "Oldest", "d", "Lisbon", BigDecimal.ONE, tents,
                Instant.parse("2024-01-01T00:00:00Z"), BigDecimal.ONE, 0, true);

        List<Item> many = new ArrayList<>();
        many.add(oldest);
        for (int i = 0; i < 119; i++) {
            many.add(baseItem((long) i, "R" + i, "d", "Lisbon", BigDecimal.ONE, tents,
                    Instant.parse("2024-03-01T00:00:00Z").minusSeconds(i), BigDecimal.ONE, 0, true));
        }
        many.add(newest);

        when(itemRepo.findAll()).thenReturn(many);

        when(imageRepo.findByItemAndIsMain(any(Item.class), eq(true))).thenReturn(Collections.emptyList());
        when(availabilityRepo.findByItemAndStatus(any(Item.class), eq(AvailabilityStatus.AVAILABLE)))
                .thenReturn(Collections.emptyList());

        List<ItemSummary> out = service.getRecentItems(500);

        assertThat(out).hasSize(100);
        assertThat(out.get(0).id()).isEqualTo(newest.getId());
    }

    // ---------------- helpers ----------------

    private Item baseItem(Long id,
                          String name,
                          String desc,
                          String location,
                          BigDecimal price,
                          Category category,
                          Instant createdAt,
                          BigDecimal avgRating,
                          int ratingCount,
                          boolean visible) {
        Item i = new Item();
        i.setId(id);
        i.setOwner(owner);
        i.setName(name);
        i.setDescription(desc);
        i.setLocation(location);
        i.setPricePerDay(price);
        i.setCategory(category);
        i.setStatus(ItemStatus.AVAILABLE);
        i.setVisible(visible);
        i.setCreatedAt(createdAt);
        i.setAvgRating(avgRating);
        i.setRatingCount(ratingCount);
        return i;
    }

    private ItemImage img(Item item, String url, boolean isMain) {
        ItemImage ii = new ItemImage(item, url, isMain);
        ii.setSortOrder(0);
        return ii;
    }

    private ItemAvailability av(Item item, LocalDate start, LocalDate end) {
        ItemAvailability ia = new ItemAvailability(item, start, end);
        ia.setStatus(AvailabilityStatus.AVAILABLE);
        return ia;
    }
}
