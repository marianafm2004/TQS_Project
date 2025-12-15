package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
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
 * KAN-17 Set equipment availability and price
 */
@ExtendWith(MockitoExtension.class)
class PriceAvailabilityServiceTest {

    @Mock private ItemRepository itemRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private AuthService authService;

    @InjectMocks private PriceAvailabilityService service;

    private AppUser testOwner;
    private Item testItem;

    @BeforeEach
    void setUp() {
        testOwner = new AppUser();
        testOwner.setId(1L);

        testItem = new Item();
        testItem.setId(100L);
        testItem.setOwner(testOwner);
        testItem.setPricePerDay(new BigDecimal("15.00"));
    }

    @Test
    void testUpdatePrice_OwnerUpdates_Success() {
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));

        service.updatePrice(1L, 100L, new BigDecimal("20.00"));

        assertEquals(new BigDecimal("20.00"), testItem.getPricePerDay());
        verify(itemRepo).save(testItem);
    }

    @Test
    void testUpdatePrice_NonOwnerAttempt_ThrowsException() {
        AppUser other = new AppUser(); other.setId(2L);

        when(authService.getUserOrThrow(2L)).thenReturn(other);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));

        assertThrows(IllegalStateException.class, () ->
                service.updatePrice(2L, 100L, new BigDecimal("10.00"))
        );

        verify(itemRepo, never()).save(any());
    }

    @Test
    void testAddAvailabilityPeriod_ValidPeriod_Success() {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
        );

        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(eq(testItem), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());

        service.addAvailabilityPeriod(1L, 100L, period);

        verify(availabilityRepo).save(any(ItemAvailability.class));
    }

    @Test
    void testAddAvailabilityPeriod_OverlappingPeriod_ThrowsException() {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
        );

        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(eq(testItem), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(new ItemAvailability()));

        assertThrows(IllegalStateException.class, () ->
                service.addAvailabilityPeriod(1L, 100L, period)
        );

        verify(availabilityRepo, never()).save(any());
    }

    @Test
    void testBlockDates_Success() {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
        );

        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(eq(testItem), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());

        service.blockDates(1L, 100L, period);

        verify(availabilityRepo).save(argThat(a -> a.getStatus() == AvailabilityStatus.BLOCKED));
    }

    @Test
    void testCheckAvailability_AvailableDates_ReturnsTrue() {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);

        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(eq(testItem), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(Collections.emptyList());

        assertTrue(service.checkAvailability(100L, start, end));
    }

    @Test
    void testCheckAvailability_UnavailableDates_ReturnsFalse() {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);

        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(eq(testItem), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(new ItemAvailability()));

        assertFalse(service.checkAvailability(100L, start, end));
    }
}
