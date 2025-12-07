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
        // Arrange
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act
        service.updatePrice(1L, 100L, new BigDecimal("20.00"));
        
        // Assert
        assertEquals(new BigDecimal("20.00"), testItem.getPricePerDay());
        verify(itemRepo, times(1)).save(testItem);
    }
    
    @Test
    void testUpdatePrice_NonOwnerAttempt_ThrowsException() {
        // Arrange
        AppUser differentUser = new AppUser();
        differentUser.setId(2L);
        
        when(authService.getUserOrThrow(2L)).thenReturn(differentUser);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            service.updatePrice(2L, 100L, new BigDecimal("10.00"));
        });
    }
    
    @Test
    void testUpdatePrice_InvalidPrice_ThrowsException() {
        // Arrange
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> {
            service.updatePrice(1L, 100L, BigDecimal.ZERO);
        });
    }
    
    @Test
    void testAddAvailabilityPeriod_ValidPeriod_Success() {
        // Arrange
        AvailabilityPeriod period = new AvailabilityPeriod(
            LocalDate.now().plusDays(1),
            LocalDate.now().plusDays(7)
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        
        // Act
        service.addAvailabilityPeriod(1L, 100L, period);
        
        // Assert
        verify(availabilityRepo, times(1)).save(any(ItemAvailability.class));
    }
    
    @Test
    void testAddAvailabilityPeriod_OverlappingPeriod_ThrowsException() {
        // Arrange
        AvailabilityPeriod period = new AvailabilityPeriod(
            LocalDate.now().plusDays(1),
            LocalDate.now().plusDays(7)
        );
        
        List<ItemAvailability> conflicts = Arrays.asList(new ItemAvailability());
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(conflicts);
        
        // Act & Assert
        assertThrows(IllegalStateException.class, () -> {
            service.addAvailabilityPeriod(1L, 100L, period);
        });
    }
    
    @Test
    void testBlockDates_Success() {
        // Arrange
        AvailabilityPeriod period = new AvailabilityPeriod(
            LocalDate.now().plusDays(1),
            LocalDate.now().plusDays(7)
        );
        
        when(authService.getUserOrThrow(1L)).thenReturn(testOwner);
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        
        // Act
        service.blockDates(1L, 100L, period);
        
        // Assert
        verify(availabilityRepo, times(1)).save(argThat(availability -> 
            availability.getStatus() == AvailabilityStatus.BLOCKED
        ));
    }
    
    @Test
    void testCheckAvailability_AvailableDates_ReturnsTrue() {
        // Arrange
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);
        
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(testItem, start, end))
            .thenReturn(Collections.emptyList());
        
        // Act
        boolean result = service.checkAvailability(100L, start, end);
        
        // Assert
        assertTrue(result);
    }
    
    @Test
    void testCheckAvailability_UnavailableDates_ReturnsFalse() {
        // Arrange
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(3);
        
        ItemAvailability conflict = new ItemAvailability();
        conflict.setStatus(AvailabilityStatus.BLOCKED);
        
        when(itemRepo.findById(100L)).thenReturn(Optional.of(testItem));
        when(availabilityRepo.findConflictingPeriods(testItem, start, end))
            .thenReturn(Arrays.asList(conflict));
        
        // Act
        boolean result = service.checkAvailability(100L, start, end);
        
        // Assert
        assertFalse(result);
    }
}