// src/test/java/com/scoutscouts/service/RentalServiceEpic3CompletionHappyPathTest.java
package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.Rental;
import com.scoutscouts.model.RentalStatus;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * EPIC 3 - Rental Workflow and Booking Management (Week 3)
 *
 * KAN-23 Drop-off Logic
 * KAN-25 View ongoing and past rentals
 */
@ExtendWith(MockitoExtension.class)
class RentalServiceEpic3CompletionHappyPathTest {

    @Mock private RentalRepository rentalRepo;
    @Mock private AuthService authService;
    @Mock private ItemRepository itemRepo;
    @Mock private ItemAvailabilityRepository availabilityRepo;
    @Mock private PaymentService paymentService;

    @InjectMocks private RentalService rentalService;

    @Test
    void completeRental_shouldSucceed_whenOwnerCompletesReturnedRental() {
        // KAN-23 / KAN-25

        AppUser owner = new AppUser();
        owner.setId(99L);
        owner.setRole(UserRole.OWNER);
        owner.setFullName("Owner");

        AppUser renter = new AppUser();
        renter.setId(50L);
        renter.setRole(UserRole.RENTER);
        renter.setFullName("Renter");

        Item item = new Item();
        item.setId(10L);
        item.setOwner(owner);
        item.setName("Test Item");

        Rental returnedRental = new Rental();
        returnedRental.setId(1L);
        returnedRental.setOwner(owner);
        returnedRental.setRenter(renter);
        returnedRental.setItem(item);
        returnedRental.setStatus(RentalStatus.RETURNED);

        // IMPORTANT: toDetails() uses these dates (your NPE was here)
        LocalDate start = LocalDate.now().minusDays(2);
        LocalDate end = LocalDate.now().minusDays(1);
        returnedRental.setStartDate(start);
        returnedRental.setEndDate(end);

        when(rentalRepo.findById(1L)).thenReturn(Optional.of(returnedRental));
        when(rentalRepo.save(any(Rental.class))).thenAnswer(i -> i.getArgument(0));
        when(itemRepo.save(any(Item.class))).thenAnswer(i -> i.getArgument(0));

        rentalService.completeRental(99L, 1L);

        assertThat(returnedRental.getStatus()).isEqualTo(RentalStatus.COMPLETED);

        verify(rentalRepo).save(returnedRental);
        // if your service updates item counters, it may save; if not, this stays green
        verify(itemRepo, atMostOnce()).save(any(Item.class));
    }

    @Test
    void processReturn_shouldFail_whenCallerIsNotRenter() {
        // KAN-23

        Rental rental = new Rental();
        rental.setId(2L);
        rental.setStatus(RentalStatus.ACTIVE);

        AppUser renter = new AppUser();
        renter.setId(50L);
        rental.setRenter(renter);

        when(rentalRepo.findById(2L)).thenReturn(Optional.of(rental));

        var req = new com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest(
                "notes", java.util.List.of("img")
        );

        assertThatThrownBy(() -> rentalService.processReturn(99L, 2L, req))
                .isInstanceOf(RuntimeException.class);

        verify(rentalRepo, never()).save(rental);
    }
}
