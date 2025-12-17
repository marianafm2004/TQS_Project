// src/test/java/com/scoutscouts/unit/AvailabilityControllerConditionBombardmentTest.java
package com.scoutscouts.unit;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.web.AvailabilityController;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-17 Set equipment availability and price
 * KAN-18 Edit or remove equipment listing
 *
 * Focus: condition/branch coverage for AvailabilityController (merge + cutting + safety).
 */
class AvailabilityControllerConditionBombardmentTest {

    private ItemRepository itemRepo;
    private ItemAvailabilityRepository availabilityRepo;
    private RentalRepository rentalRepo;
    private AuthService authService;

    private AvailabilityController controller;

    private AppUser owner;
    private Item item;

    @BeforeEach
    void setUp() {
        itemRepo = mock(ItemRepository.class);
        availabilityRepo = mock(ItemAvailabilityRepository.class);
        rentalRepo = mock(RentalRepository.class);
        authService = mock(AuthService.class);

        controller = new AvailabilityController(itemRepo, availabilityRepo, rentalRepo, authService);

        owner = new AppUser();
        owner.setId(1L);
        owner.setRole(UserRole.OWNER);

        item = new Item();
        item.setId(100L);
        item.setOwner(owner);

        // Used by all controller endpoints in this test class => NOT an unnecessary stub
        when(itemRepo.findById(100L)).thenReturn(Optional.of(item));
    }

    @Test
    void getAvailability_shouldMapEntitiesToIdStartEndMaps() {
        // KAN-17
        ItemAvailability a1 = new ItemAvailability(item, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 5));
        a1.setId(10L);
        a1.setStatus(AvailabilityStatus.AVAILABLE);

        when(availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)).thenReturn(List.of(a1));

        ResponseEntity<List<Map<String, Object>>> resp = controller.getAvailability(100L);

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody()).hasSize(1);
        assertThat(resp.getBody().get(0)).containsEntry("id", 10L);
        assertThat(resp.getBody().get(0)).containsEntry("startDate", LocalDate.of(2026, 1, 1));
        assertThat(resp.getBody().get(0)).containsEntry("endDate", LocalDate.of(2026, 1, 5));
    }

    @Test
    void addAvailability_shouldMergeOverlappingAndAdjacentPeriods_andReplaceExisting() {
        // KAN-17
        when(authService.getUserOrThrow(1L)).thenReturn(owner);

        ItemAvailability existing = new ItemAvailability(item, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3));
        existing.setStatus(AvailabilityStatus.AVAILABLE);

        when(availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)).thenReturn(List.of(existing));

        List<AvailabilityPeriod> periods = List.of(
                new AvailabilityPeriod(LocalDate.of(2026, 1, 4), LocalDate.of(2026, 1, 6)), // adjacent => merge
                new AvailabilityPeriod(LocalDate.of(2026, 1, 8), LocalDate.of(2026, 1, 9))  // separate
        );

        controller.addAvailability(100L, periods, 1L);

        verify(availabilityRepo).deleteAll(List.of(existing));

        ArgumentCaptor<ItemAvailability> cap = ArgumentCaptor.forClass(ItemAvailability.class);
        verify(availabilityRepo, times(2)).save(cap.capture());

        List<ItemAvailability> saved = cap.getAllValues();
        assertThat(saved).hasSize(2);

        assertThat(saved).anySatisfy(ia -> {
            assertThat(ia.getStartDate()).isEqualTo(LocalDate.of(2026, 1, 1));
            assertThat(ia.getEndDate()).isEqualTo(LocalDate.of(2026, 1, 6));
        });
        assertThat(saved).anySatisfy(ia -> {
            assertThat(ia.getStartDate()).isEqualTo(LocalDate.of(2026, 1, 8));
            assertThat(ia.getEndDate()).isEqualTo(LocalDate.of(2026, 1, 9));
        });
    }

    @Test
    void addAvailability_shouldRejectNotOwner() {
        // KAN-18
        AppUser other = new AppUser();
        other.setId(2L);
        when(authService.getUserOrThrow(2L)).thenReturn(other);

        assertThatThrownBy(() -> controller.addAvailability(
                100L,
                List.of(new AvailabilityPeriod(LocalDate.now().plusDays(1), LocalDate.now().plusDays(2))),
                2L
        )).isInstanceOf(IllegalStateException.class)
          .hasMessage("Not your item");

        verify(availabilityRepo, never()).save(any());
        verify(availabilityRepo, never()).deleteAll(any());
    }

    @Test
    void removeDates_shouldReturn403_whenNotOwnerIdMatchesHeaderCondition() {
        // KAN-18
        ResponseEntity<Object> resp = controller.removeDates(
                100L,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 2),
                999L
        );

        assertThat(resp.getStatusCode().value()).isEqualTo(403);
        verify(rentalRepo, never()).findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(any(), any(), any());
    }

    @Test
    void removeDates_shouldReturn409_whenActiveRentalExists_andBodyHasErrorKey() {
        // KAN-18
        Rental active = new Rental();
        active.setStatus(RentalStatus.ACTIVE);

        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                eq(item), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(active));

        ResponseEntity<Object> resp = controller.removeDates(
                100L,
                LocalDate.of(2026, 1, 10),
                LocalDate.of(2026, 1, 12),
                1L
        );

        assertThat(resp.getStatusCode().value()).isEqualTo(409);

        Object body = resp.getBody();
        assertThat(body).isNotNull();
        assertThat(body).isInstanceOf(Map.class);

        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) body;

        // << replaced the failing containsKey() line with a simple JUnit assertion
        assertTrue(map.containsKey("error"));

        verify(availabilityRepo, never()).deleteAll(any());
        verify(availabilityRepo, never()).save(any());
    }

    @Test
    void removeDates_shouldCutExistingPeriods_intoBeforeAndAfter_whenRemovingMiddle() {
        // KAN-17 / KAN-18
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(eq(item), any(), any()))
                .thenReturn(List.of());

        ItemAvailability existing = new ItemAvailability(item, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));
        existing.setStatus(AvailabilityStatus.AVAILABLE);

        when(availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)).thenReturn(List.of(existing));

        ResponseEntity<Object> resp = controller.removeDates(
                100L,
                LocalDate.of(2026, 1, 4),
                LocalDate.of(2026, 1, 6),
                1L
        );

        assertThat(resp.getStatusCode().value()).isEqualTo(204);
        verify(availabilityRepo).deleteAll(List.of(existing));

        ArgumentCaptor<ItemAvailability> cap = ArgumentCaptor.forClass(ItemAvailability.class);
        verify(availabilityRepo, times(2)).save(cap.capture());

        List<ItemAvailability> saved = cap.getAllValues();
        assertThat(saved).anySatisfy(ia -> {
            assertThat(ia.getStartDate()).isEqualTo(LocalDate.of(2026, 1, 1));
            assertThat(ia.getEndDate()).isEqualTo(LocalDate.of(2026, 1, 3));
        });
        assertThat(saved).anySatisfy(ia -> {
            assertThat(ia.getStartDate()).isEqualTo(LocalDate.of(2026, 1, 7));
            assertThat(ia.getEndDate()).isEqualTo(LocalDate.of(2026, 1, 10));
        });
    }

    @Test
    void removeDates_shouldKeepUnrelatedPeriods() {
        // KAN-18
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(eq(item), any(), any()))
                .thenReturn(List.of());

        ItemAvailability existing = new ItemAvailability(item, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3));
        existing.setStatus(AvailabilityStatus.AVAILABLE);

        when(availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)).thenReturn(List.of(existing));

        ResponseEntity<Object> resp = controller.removeDates(
                100L,
                LocalDate.of(2026, 2, 1),
                LocalDate.of(2026, 2, 2),
                1L
        );

        assertThat(resp.getStatusCode().value()).isEqualTo(204);

        verify(availabilityRepo).deleteAll(List.of(existing));
        verify(availabilityRepo).save(argThat(ia ->
                ia.getStartDate().equals(LocalDate.of(2026, 1, 1)) &&
                ia.getEndDate().equals(LocalDate.of(2026, 1, 3))
        ));
    }
}
