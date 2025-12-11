package com.scoutscouts.service.epic2;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemAvailability;
import com.scoutscouts.model.Rental;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.RentalService; 
import com.scoutscouts.web.dto.RentalDtos.RentalRequest;
import com.scoutscouts.model.RentalStatus;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.math.BigDecimal; 
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RentalServiceTest {

    @Mock private RentalRepository rentalRepo; 
    @Mock private AuthService authService; 
    @Mock private com.scoutscouts.repository.ItemRepository itemRepo;
    @Mock private com.scoutscouts.repository.ItemAvailabilityRepository availabilityRepo;
    @Mock private com.scoutscouts.service.PaymentService paymentService;

    @InjectMocks private RentalService rentalService;

    private final Long rentalEndpoint = 1L;
    private final Long itemId = 42L;
    private final LocalDate tStart = LocalDate.of(2026, 10, 20);
    private final LocalDate tEnd = LocalDate.of(2026, 10, 25); 
    private RentalRequest validReq;
    private Item mockItem;
    private AppUser mockRenter;

    @BeforeEach
    void setUp() {
        mockRenter = new AppUser(); 
        mockRenter.setId(rentalEndpoint);
        mockRenter.setRole(com.scoutscouts.model.UserRole.RENTER);

        AppUser mockOwner = new AppUser(); mockOwner.setId(99L);
        
        mockItem = new Item();
        mockItem.setId(itemId);
        mockItem.setOwner(mockOwner);
        mockItem.setPricePerDay(BigDecimal.valueOf(10));

        validReq = new RentalRequest(itemId, tStart, tEnd, "notes", "card", "12/26", "123");

        when(authService.getUserOrThrow(rentalEndpoint)).thenReturn(mockRenter);
        when(itemRepo.findById(itemId)).thenReturn(java.util.Optional.of(mockItem));
    }

    // EPIC3 -> Prevent overlaping bookings (KAN-26)

    @Test
    void createRental_ShouldThrow_WhenUserIsNotRenter() {
        mockRenter.setRole(com.scoutscouts.model.UserRole.OWNER);

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, validReq))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Only users with RENTER role can create rental requests");

        verify(rentalRepo, never()).save(any());
    }

    @Test
    void createRental_ShouldThrow_WhenRentingOwnItem() {
        mockItem.getOwner().setId(rentalEndpoint); 

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, validReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("You cannot rent your own item");

        verify(rentalRepo, never()).save(any());
    }

    @Test
    void createRental_ShouldThrow_WhenStartDateIsInThePast() {
        LocalDate pastDate = LocalDate.now().minusDays(1);
        
        RentalRequest pastReq = new RentalRequest(
            itemId, pastDate, pastDate.plusDays(5), validReq.notes(), validReq.cardNumber(), validReq.cardExpiry(), validReq.cardCvc()
        );

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, pastReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Start date cannot be in the past");

        verify(rentalRepo, never()).save(any());
    }

    @Test
    void createRental_ShouldThrow_WhenOwnerHasNotMarkedItemAsAvailable() {

        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        
        when(availabilityRepo.findAvailablePeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        
        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, validReq))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Item is not marked as available by the owner on:");
            
        verify(rentalRepo, never()).save(any());
    }


    @Test
    void createRental_ShouldThrow_WhenOverlapIsConfirmed() {
        ItemAvailability validAvailablePeriod = new ItemAvailability();
        validAvailablePeriod.setStartDate(tStart.minusDays(1)); 
        validAvailablePeriod.setEndDate(tEnd.plusDays(1));      
        
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        when(availabilityRepo.findAvailablePeriods(any(), any(), any()))
            .thenReturn(List.of(validAvailablePeriod));

        Rental mockOverlapRental = new Rental();
        mockOverlapRental.setId(999L); 
        mockOverlapRental.setStatus(RentalStatus.CONFIRMED); 
        
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            any(Item.class), any(LocalDate.class), any(LocalDate.class)))
            .thenReturn(List.of(mockOverlapRental)); 

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, validReq))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Item is already booked by another user for these dates");

        verify(rentalRepo, never()).save(any());
    }
    

    @Test
    void createRental_Successful_WhenNoOverlapIsFound() {

        ItemAvailability validAvailablePeriod = new ItemAvailability();
        validAvailablePeriod.setStartDate(tStart.minusDays(1)); 
        validAvailablePeriod.setEndDate(tEnd.plusDays(1));
        
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(Collections.emptyList());
        when(availabilityRepo.findAvailablePeriods(any(), any(), any()))
            .thenReturn(List.of(validAvailablePeriod));
            

        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            any(Item.class), any(LocalDate.class), any(LocalDate.class)))
            .thenReturn(Collections.emptyList());
        
        when(paymentService.processPayment(any(), any(), any(), any())).thenReturn(true);

        when(rentalRepo.save(any(Rental.class))).thenAnswer(invocation -> {
            Rental rentalToSave = invocation.getArgument(0);
            rentalToSave.setId(100L); 
            return rentalToSave;
        });

        rentalService.createRentalRequest(rentalEndpoint, validReq);

        verify(rentalRepo, times(1)).save(any(Rental.class));
    }



    // EPIC3 -> View ongoing and past rentals (KAN-25)

    @Test
    void getRentalsByOwner_ShouldReturnCorrectSummaryList() {

        AppUser mockOwner = new AppUser();
        mockOwner.setId(rentalEndpoint); 
        mockOwner.setRole(UserRole.OWNER); 
        
        Rental rental1 = new Rental(); rental1.setId(1L);
        rental1.setOwner(mockOwner); 
        rental1.setRenter(new AppUser()); 
        rental1.setItem(new Item());     
        
        Rental rental2 = new Rental(); rental2.setId(2L);
        rental2.setOwner(mockOwner);
        rental2.setRenter(new AppUser());
        rental2.setItem(new Item());
        
        List<Rental> mockRentals = List.of(rental1, rental2);


        when(authService.getUserOrThrow(rentalEndpoint)).thenReturn(mockOwner);
        when(rentalRepo.findByOwner(mockOwner)).thenReturn(mockRentals);


        List<RentalSummary> results = rentalService.getRentalsByOwner(rentalEndpoint);


        assertThat(results).hasSize(2);
        assertThat(results.stream().map(RentalSummary::id).toList())
            .containsExactlyInAnyOrder(1L, 2L);


        verify(rentalRepo, times(1)).findByOwner(mockOwner);
    }


    // EPIC3 -> Track rentals requests status (KAN-25)

    @Test
    void getRentalsByRenter_ShouldReturnCorrectSummaryList() {
     
        Long renterId = 1L; 
        AppUser mockRenter = new AppUser();
        mockRenter.setId(renterId); 
        mockRenter.setRole(com.scoutscouts.model.UserRole.RENTER);
        
        Rental rental1 = new Rental(); rental1.setId(1L); 
        rental1.setRenter(mockRenter); 
        rental1.setOwner(new AppUser()); 
        rental1.setItem(new Item());     
        
        Rental rental2 = new Rental(); rental2.setId(2L);
        rental2.setRenter(mockRenter);
        rental2.setOwner(new AppUser());
        rental2.setItem(new Item());
        
        List<Rental> mockRentals = List.of(rental1, rental2);


        when(authService.getUserOrThrow(renterId)).thenReturn(mockRenter);
        when(rentalRepo.findByRenter(mockRenter)).thenReturn(mockRentals);


        List<RentalSummary> results = rentalService.getRentalsByRenter(renterId);


        assertThat(results).hasSize(2);
        assertThat(results.stream().map(RentalSummary::id).collect(Collectors.toList()))
            .containsExactlyInAnyOrder(1L, 2L);


        verify(rentalRepo, times(1)).findByRenter(mockRenter);
    }
}