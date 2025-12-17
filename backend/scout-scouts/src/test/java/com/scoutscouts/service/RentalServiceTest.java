package com.scoutscouts.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyList;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemAvailability;
import com.scoutscouts.model.Rental;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.web.dto.RentalDtos.RentalDetails;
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

    @Test
    void processRentalDecision_ShouldAutoCancelOverlappingPendings() {
        Long approvedId = 100L;
        Long otherId = 101L;
        
        Rental approvedRental = new Rental(); 
        approvedRental.setId(approvedId);
        approvedRental.setStatus(RentalStatus.PENDING);
        approvedRental.setStartDate(LocalDate.now());
        approvedRental.setEndDate(LocalDate.now().plusDays(2));
        approvedRental.setItem(new Item());
        approvedRental.setOwner(new AppUser()); approvedRental.getOwner().setId(99L); 
        approvedRental.setRenter(new AppUser()); approvedRental.getRenter().setId(50L); 

        Rental conflictingRental = new Rental(); 
        conflictingRental.setId(otherId);
        conflictingRental.setStatus(RentalStatus.PENDING);
        conflictingRental.setRenter(new AppUser()); 

        when(rentalRepo.findById(approvedId)).thenReturn(java.util.Optional.of(approvedRental));
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(any(), any(), any()))
            .thenReturn(List.of(approvedRental, conflictingRental));

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(true, "Approved", null);
        
        rentalService.processRentalDecision(99L, approvedId, decision);

        assertThat(approvedRental.getStatus()).isEqualTo(RentalStatus.CONFIRMED);
        assertThat(conflictingRental.getStatus()).isEqualTo(RentalStatus.CANCELLED);
        verify(rentalRepo).save(conflictingRental);
    }


    @Test
    void createRental_ShouldThrow_WhenOwnerManuallyBlockedDates() {

        AppUser renter = new AppUser();
        renter.setId(1L);
        renter.setRole(com.scoutscouts.model.UserRole.RENTER); 

        Item item = new Item();
        item.setId(55L);
        item.setOwner(new AppUser());
        item.getOwner().setId(99L); 

        ItemAvailability blockedPeriod = new ItemAvailability();
        when(availabilityRepo.findConflictingPeriods(any(), any(), any()))
            .thenReturn(List.of(blockedPeriod));
            
        when(itemRepo.findById(any())).thenReturn(java.util.Optional.of(item));
        when(authService.getUserOrThrow(any())).thenReturn(renter); 

        RentalRequest req = new RentalRequest(55L, LocalDate.now(), LocalDate.now().plusDays(1), "Notes", "Card", "12/26", "123");

        assertThatThrownBy(() -> rentalService.createRentalRequest(1L, req))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Item is manually blocked by the owner");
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

    @Test
    void processReturn_ShouldSucceed_WithPhotos() {
        Long rentalId = 300L;
        Rental rental = new Rental();
        rental.setRenter(mockRenter);
        rental.setStatus(RentalStatus.ACTIVE);
        
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(1));
        rental.setItem(new Item());
        rental.setOwner(new AppUser());
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest("Returned", List.of("proof.jpg"));

        rentalService.processReturn(rentalEndpoint, rentalId, req);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.RETURNED);
        verify(rentalRepo).save(rental);
    }

    @Test
    void processReturn_ShouldThrow_WithoutPhotos() {
        Long rentalId = 300L;
        Rental rental = new Rental();
        rental.setRenter(mockRenter);
        rental.setStatus(RentalStatus.ACTIVE);
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest("Returned", null); // Sem fotos

        assertThatThrownBy(() -> rentalService.processReturn(rentalEndpoint, rentalId, req))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getRentalDetails_ShouldCalculateAuthorizationFlag() {
        Long renterId = 50L;
        Long ownerId = 99L;
        
        Rental rental = new Rental();
        rental.setId(1L);
        rental.setItem(new Item());
        rental.setRenter(new AppUser()); rental.getRenter().setId(renterId);
        rental.setOwner(new AppUser()); rental.getOwner().setId(ownerId);
        rental.setStartDate(LocalDate.now()); rental.setEndDate(LocalDate.now());

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        RentalDetails details = rentalService.getRentalDetails(renterId, 1L);
        
        assertThat(details).isNotNull();
    }


    // EPIC3 -> Track rentals requests status (KAN-25)

    @Test
    void getRentalsByRenter_ShouldReturnCorrectSummaryList() {
     
        Long renterId = 1L; 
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
        assertThat(results.stream().map(RentalSummary::id).toList())
            .containsExactlyInAnyOrder(1L, 2L);


        verify(rentalRepo, times(1)).findByRenter(mockRenter);
    }



    // EPIC3 -> Drop-off Logic (KAN-23)

    @Test
    void processRentalDecision_ShouldApprove_WhenOwnerConfirms() {
    
        Long rentalId = 100L;
        Long ownerId = 99L;
        
        AppUser owner = new AppUser(); owner.setId(ownerId);
        AppUser renter = new AppUser(); renter.setId(50L); 
        renter.setFullName("Renter Teste");

        Item item = new Item(); item.setOwner(owner); item.setPricePerDay(BigDecimal.TEN);
        
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setOwner(owner);
        rental.setRenter(renter); 
        rental.setItem(item);
        rental.setStatus(RentalStatus.PENDING);
        rental.setStartDate(LocalDate.now().plusDays(1));
        rental.setEndDate(LocalDate.now().plusDays(3));

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(true, "Approved!", null);

        rentalService.processRentalDecision(ownerId, rentalId, decision);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.CONFIRMED);
        verify(rentalRepo).save(rental);
    }

    @Test
    void processRentalDecision_ShouldReject_WhenOwnerDeclines() {

        Long rentalId = 101L;
        Long ownerId = 99L;
        
        AppUser owner = new AppUser(); owner.setId(ownerId);
        AppUser renter = new AppUser(); renter.setId(50L); 

        Item item = new Item(); item.setOwner(owner); item.setPricePerDay(BigDecimal.TEN);

        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setOwner(owner);
        rental.setRenter(renter); 
        rental.setItem(item);     
        rental.setStatus(RentalStatus.PENDING);
        rental.setStartDate(LocalDate.now()); 
        rental.setEndDate(LocalDate.now().plusDays(1)); 

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(false, "No thanks", "Unavailable");

        rentalService.processRentalDecision(ownerId, rentalId, decision);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.CANCELLED);
        verify(rentalRepo).save(rental);
    }

    @Test
    void processDropOff_ShouldUpdateStatus_WhenConfimedIsReady() {
        Long rentalId = 102L;
        Long ownerId = 99L;
        
        AppUser owner = new AppUser(); owner.setId(ownerId);
        Item item = new Item(); item.setId(1L); item.setOwner(owner); item.setPricePerDay(BigDecimal.TEN); item.setName("Item");

        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setOwner(owner);
        rental.setRenter(new AppUser()); 
        rental.setItem(item); 
        rental.setStatus(RentalStatus.CONFIRMED); 
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(1));

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest dropOffReq = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Pickup at my house", List.of("photo1.jpg"));

        rentalService.processDropOff(ownerId, rentalId, dropOffReq);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.READY_FOR_PICKUP);
        assertThat(rental.getPickupInstructions()).isEqualTo("Pickup at my house");
        verify(rentalRepo).save(rental);
    }

    @Test
    void processRentalDecision_ShouldThrow_WhenUserIsNotOwner() {
        Long rentalId = 100L;
        Rental rental = new Rental();
        rental.setOwner(new AppUser()); rental.getOwner().setId(999L); 
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(true, "Ok", null);

        assertThatThrownBy(() -> rentalService.processRentalDecision(rentalEndpoint, rentalId, decision))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Only the owner can manage this request");
    }

    @Test
    void processRentalDecision_ShouldCancel_WhenRejectingConfirmed() {
        Long rentalId = 100L;
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setOwner(new AppUser()); rental.getOwner().setId(rentalEndpoint);
        rental.setStatus(RentalStatus.CONFIRMED);
        
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(1));
        rental.setItem(new Item()); 
        rental.setRenter(new AppUser()); 
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(false, "Sorry, double booked", null);

        rentalService.processRentalDecision(rentalEndpoint, rentalId, decision);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.CANCELLED);
        verify(rentalRepo).save(rental);
    }

    @Test
    void processPickup_ShouldSucceed_WhenConfirmingCondition() {
        Long rentalId = 200L;
        Rental rental = new Rental();
        rental.setRenter(mockRenter);
        rental.setStatus(RentalStatus.READY_FOR_PICKUP);
        
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(1));
        rental.setItem(new Item());
        rental.setOwner(new AppUser());
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(true, "All good");

        rentalService.processPickup(rentalEndpoint, rentalId, req);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.ACTIVE);
        assertThat(rental.isRenterConfirmedCondition()).isTrue();
        verify(rentalRepo).save(rental);
    }

    @Test
    void processPickup_ShouldDispute_WhenRejectingCondition() {
        Long rentalId = 200L;
        Rental rental = new Rental();
        rental.setRenter(mockRenter);
        rental.setStatus(RentalStatus.READY_FOR_PICKUP);
        
        rental.setStartDate(LocalDate.now());
        rental.setEndDate(LocalDate.now().plusDays(1));
        rental.setItem(new Item());
        rental.setOwner(new AppUser());
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(false, "Item broken");

        rentalService.processPickup(rentalEndpoint, rentalId, req);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.DISPUTED);
        assertThat(rental.isRenterConfirmedCondition()).isFalse();
    }

    @Test
    void processPickup_ShouldThrow_WhenStateInvalid() {
        Long rentalId = 200L;
        Rental rental = new Rental();
        rental.setRenter(mockRenter);
        rental.setStatus(RentalStatus.PENDING); 
        
        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));
        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(true, "");

        assertThatThrownBy(() -> rentalService.processPickup(rentalEndpoint, rentalId, req))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Item is not ready for pickup yet");
    }

    @Test
    void processDropOff_ShouldThrow_WhenPhotosMissing() {
        Rental rental = new Rental();
        rental.setOwner(new AppUser()); rental.getOwner().setId(99L);
        rental.setStatus(RentalStatus.CONFIRMED);

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest reqNull = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Instr", null);
            
        assertThatThrownBy(() -> rentalService.processDropOff(99L, 1L, reqNull))
            .isInstanceOf(IllegalArgumentException.class);
            
        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest reqEmpty = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Instr", Collections.emptyList());

        assertThatThrownBy(() -> rentalService.processDropOff(99L, 1L, reqEmpty))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void processDropOff_ShouldThrow_WhenStatusNotConfirmed() {
        Rental rental = new Rental();
        rental.setOwner(new AppUser()); rental.getOwner().setId(99L);
        rental.setStatus(RentalStatus.PENDING);

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));
        
        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Instr", List.of("img"));

        assertThatThrownBy(() -> rentalService.processDropOff(99L, 1L, req))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Rental must be CONFIRMED before drop-off");
    }

    @Test
    void processPickup_ShouldThrow_WhenUserIsNotRenter() {
        Rental rental = new Rental();
        rental.setRenter(new AppUser()); rental.getRenter().setId(50L);

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(true, "Ok");

        assertThatThrownBy(() -> rentalService.processPickup(99L, 1L, req))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Only renter can pickup item");
    }

    @Test
    void processReturn_ShouldThrow_WhenStatusNotActive() {
        Rental rental = new Rental();
        rental.setRenter(new AppUser()); rental.getRenter().setId(50L);
        rental.setStatus(RentalStatus.READY_FOR_PICKUP);

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest("Notes", List.of("img"));

        assertThatThrownBy(() -> rentalService.processReturn(50L, 1L, req))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Rental is not active");
    }



    // EPIC3 -> Request equipment rental (KAN-22)

    @Test
    void createRental_ShouldThrow_WhenEndDateIsBeforeStartDate() {
        RentalRequest invalidReq = new RentalRequest(
            itemId, tEnd, tStart, "notes", "card", "12/26", "123" // Datas trocadas
        );

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, invalidReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("End date must be after start date");

        verify(rentalRepo, never()).save(any());
    }

    @Test
    void createRental_ShouldThrow_WhenPaymentFails() {
        when(availabilityRepo.findConflictingPeriods(any(), any(), any())).thenReturn(Collections.emptyList());
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(any(), any(), any()))
            .thenReturn(Collections.emptyList());
            
        when(paymentService.processPayment(any(), any(), any(), any()))
            .thenThrow(new IllegalArgumentException("Insufficient funds"));

        assertThatThrownBy(() -> rentalService.createRentalRequest(rentalEndpoint, validReq))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Insufficient funds");

        verify(rentalRepo, never()).save(any());
    }

    @Test
    void createRental_ShouldSetMinimumOneDay_WhenDatesAreSame() {
        RentalRequest sameDayReq = new RentalRequest(
            itemId, tStart, tStart, "Same day", "card", "12/26", "123"
        );
        
        when(itemRepo.findById(itemId)).thenReturn(java.util.Optional.of(mockItem));
        when(paymentService.processPayment(any(), any(), any(), any())).thenReturn(true);
        when(rentalRepo.save(any(Rental.class))).thenAnswer(i -> i.getArgument(0));

        RentalDetails details = rentalService.createRentalRequest(rentalEndpoint, sameDayReq);

        assertThat(details.totalPrice()).isEqualByComparingTo("10.00");
    }

    @Test
    void createRental_ShouldCalculate1Day_WhenStartEqualsEnd() {
        LocalDate sameDay = LocalDate.of(2026, 5, 20);
        RentalRequest req = new RentalRequest(1L, sameDay, sameDay, "Notes", "Card", "12/26", "123");
        
        Item item = new Item();
        item.setPricePerDay(BigDecimal.valueOf(50.00));
        item.setOwner(new AppUser()); item.getOwner().setId(99L);
        
        AppUser renter = new AppUser(); renter.setId(1L); renter.setRole(com.scoutscouts.model.UserRole.RENTER);

        when(authService.getUserOrThrow(1L)).thenReturn(renter);
        when(itemRepo.findById(1L)).thenReturn(java.util.Optional.of(item));
        when(availabilityRepo.findConflictingPeriods(any(), any(), any())).thenReturn(Collections.emptyList());
        when(rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(any(), any(), any()))
            .thenReturn(Collections.emptyList());

        when(paymentService.processPayment(any(), any(), any(), any())).thenReturn(true);
        when(rentalRepo.save(any(Rental.class))).thenAnswer(i -> i.getArgument(0));

        RentalDetails details = rentalService.createRentalRequest(1L, req);

        assertThat(details.totalPrice()).isEqualByComparingTo("50.00");
    }




    // EPIC1 -> Renter/Owner Dashboard (KAN-13)

    @Test
    void getActiveRentalsByOwner_ShouldCallRepositoryWithCorrectStatuses() {

        Long ownerId = 99L; 
        AppUser owner = new AppUser(); owner.setId(ownerId);
        
        when(authService.getUserOrThrow(ownerId)).thenReturn(owner);
        
        Rental rental = new Rental(); 
        rental.setId(1L); 
        rental.setStartDate(LocalDate.now());
        rental.setOwner(owner);
        rental.setRenter(new AppUser());
        rental.setItem(new Item());
        
        when(rentalRepo.findByOwnerAndStatusIn(any(), anyList()))
            .thenReturn(List.of(rental));

        List<RentalSummary> results = rentalService.getActiveRentalsByOwner(ownerId);

        assertThat(results).hasSize(1);
        verify(rentalRepo).findByOwnerAndStatusIn(eq(owner), anyList());
    }

    @Test
    void getActiveRentalsByItem_ShouldCallRepositoryWithCorrectStatuses() {

        Long targetItemId = 42L;
        Item item = new Item(); item.setId(targetItemId);
        
        when(itemRepo.findById(targetItemId)).thenReturn(java.util.Optional.of(item));
        
        Rental rental = new Rental(); 
        rental.setId(2L); 
        rental.setStartDate(LocalDate.now());
        rental.setOwner(new AppUser());
        rental.setRenter(new AppUser());
        rental.setItem(item);
        
        when(rentalRepo.findByItemAndStatusIn(any(), any()))
            .thenReturn(List.of(rental));

        List<RentalSummary> results = rentalService.getActiveRentalsByItem(targetItemId);

        assertThat(results).hasSize(1);
        verify(rentalRepo).findByItemAndStatusIn(eq(item), anyList());
    }
    
    @Test
    void getAllRentalsByItem_ShouldReturnAllHistory() {

        Item item = new Item(); item.setId(itemId);
        
        when(itemRepo.findById(itemId)).thenReturn(java.util.Optional.of(item));
        when(rentalRepo.findByItemOrderByCreatedAtDesc(item)).thenReturn(java.util.Collections.emptyList());

        rentalService.getAllRentalsByItem(itemId);

        verify(rentalRepo).findByItemOrderByCreatedAtDesc(item);
    }




    // EPIC4 -> Transaction history for owners (KNA-31)

    @Test
    void getRentalsByOwner_ShouldMapFinancialDataCorrectly() {
        Long ownerId = 99L; 
        AppUser owner = new AppUser(); owner.setId(ownerId); owner.setFullName("Rich Owner");
        
        Rental lucrativeRental = new Rental();
        lucrativeRental.setId(500L);
        lucrativeRental.setOwner(owner);
        lucrativeRental.setRenter(new AppUser()); 
        lucrativeRental.setItem(new Item());   
        lucrativeRental.getItem().setName("Canoa");
        lucrativeRental.setStatus(RentalStatus.COMPLETED);
        lucrativeRental.setTotalPrice(BigDecimal.valueOf(150.75)); 
        lucrativeRental.setCreatedAt(java.time.Instant.now());

        when(authService.getUserOrThrow(ownerId)).thenReturn(owner);
        when(rentalRepo.findByOwner(owner)).thenReturn(List.of(lucrativeRental));

        List<RentalSummary> results = rentalService.getRentalsByOwner(ownerId);

        assertThat(results).hasSize(1);
        RentalSummary summary = results.get(0);
        
        assertThat(summary.status()).isEqualTo(RentalStatus.COMPLETED);
        assertThat(summary.totalPrice()).isEqualByComparingTo("150.75");
        assertThat(summary.ownerName()).isEqualTo("Rich Owner");
    }


    @Test
    void getRentalsByOwner_ShouldReturnEmptyList_WhenNoTransactionsExist() {
        Long ownerId = 50L;
        AppUser owner = new AppUser(); owner.setId(ownerId);
        
        when(authService.getUserOrThrow(ownerId)).thenReturn(owner);
        when(rentalRepo.findByOwner(owner)).thenReturn(java.util.Collections.emptyList());

        List<RentalSummary> results = rentalService.getRentalsByOwner(ownerId);

        assertThat(results).isEmpty();
        verify(rentalRepo).findByOwner(owner);
    }

    @Test
    void getRentalsByOwner_ShouldThrow_WhenUserDoesNotExist() {

        Long invalidId = 999L;

        when(authService.getUserOrThrow(invalidId))
            .thenThrow(new IllegalArgumentException("User not found"));

        assertThatThrownBy(() -> rentalService.getRentalsByOwner(invalidId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("User not found");
            
        verify(rentalRepo, never()).findByOwner(any());
    }


    @Test
    void completeRental_ShouldThrow_WhenUserIsNotOwner() {
        Rental rental = new Rental();
        rental.setOwner(new AppUser()); rental.getOwner().setId(99L);
        
        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        assertThatThrownBy(() -> rentalService.completeRental(50L, 1L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Only the owner can complete the rental.");
    }

    @Test
    void completeRental_ShouldThrow_WhenStatusIsNotReturned() {
        Rental rental = new Rental();
        rental.setOwner(new AppUser()); rental.getOwner().setId(99L);
        rental.setStatus(RentalStatus.ACTIVE);

        when(rentalRepo.findById(1L)).thenReturn(java.util.Optional.of(rental));

        assertThatThrownBy(() -> rentalService.completeRental(99L, 1L))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Rental must be RETURNED before completion.");
    }




    // Cancel rental

    @Test
    void cancelRental_ShouldSucceed_WhenPending_ByRenter() {
        Long rentalId = 100L;
        Long renterId = 50L;
        
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setStatus(RentalStatus.PENDING);
        rental.setRenter(new AppUser()); rental.getRenter().setId(renterId);
        rental.setItem(new Item()); rental.getItem().setOwner(new AppUser()); rental.getItem().getOwner().setId(99L);

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        rentalService.cancelRental(rentalId, renterId);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.CANCELLED);
        assertThat(rental.getCancelledBy()).isEqualTo(renterId);
        assertThat(rental.getCancelledAt()).isNotNull();
        verify(rentalRepo).save(rental);
    }

    @Test
    void cancelRental_ShouldSucceed_WhenConfirmed_AndMoreThan24hBefore() {
        Long rentalId = 100L;
        Long renterId = 50L;
        
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setStatus(RentalStatus.CONFIRMED);
        rental.setRenter(new AppUser()); rental.getRenter().setId(renterId);
        rental.setItem(new Item()); rental.getItem().setOwner(new AppUser()); rental.getItem().getOwner().setId(99L);
        
        rental.setStartDate(LocalDate.now().plusDays(5)); 

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        rentalService.cancelRental(rentalId, renterId);

        assertThat(rental.getStatus()).isEqualTo(RentalStatus.CANCELLED);
        verify(rentalRepo).save(rental);
    }

    @Test
    void cancelRental_ShouldThrow_WhenConfirmed_AndLessThan24h() {
        Long rentalId = 100L;
        Long renterId = 50L;
        
        Rental rental = new Rental();
        rental.setId(rentalId);
        rental.setStatus(RentalStatus.CONFIRMED);
        rental.setRenter(new AppUser()); rental.getRenter().setId(renterId);
        rental.setItem(new Item()); rental.getItem().setOwner(new AppUser()); rental.getItem().getOwner().setId(99L);
        
        rental.setStartDate(LocalDate.now()); 

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        assertThatThrownBy(() -> rentalService.cancelRental(rentalId, renterId))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("cancelamento só é permitido até 24 horas antes");
            
        verify(rentalRepo, never()).save(any());
    }

    @Test
    void cancelRental_ShouldThrow_WhenUserNotAuthorized() {
        Long rentalId = 100L;
        Long randomUserId = 999L; 
        
        Rental rental = new Rental();
        rental.setRenter(new AppUser()); rental.getRenter().setId(50L);
        rental.setItem(new Item()); rental.getItem().setOwner(new AppUser()); rental.getItem().getOwner().setId(99L);

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        assertThatThrownBy(() -> rentalService.cancelRental(rentalId, randomUserId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Não tens permissão para cancelar este aluguer.");
    }

    @Test
    void cancelRental_ShouldThrow_WhenAlreadyCancelled() {
        Long rentalId = 100L;
        Long renterId = 50L;
        
        Rental rental = new Rental();
        rental.setStatus(RentalStatus.CANCELLED);
        rental.setRenter(new AppUser()); rental.getRenter().setId(renterId);
        rental.setItem(new Item()); rental.getItem().setOwner(new AppUser()); rental.getItem().getOwner().setId(99L);

        when(rentalRepo.findById(rentalId)).thenReturn(java.util.Optional.of(rental));

        assertThatThrownBy(() -> rentalService.cancelRental(rentalId, renterId))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("já foi finalizado ou cancelado");
    }
}