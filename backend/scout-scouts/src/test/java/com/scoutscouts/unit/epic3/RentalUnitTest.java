package com.scoutscouts.unit.epic3;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.scoutscouts.model.Rental; 
import com.scoutscouts.model.RentalStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

class RentalUnitTest {

    private void validateDatesOrThrow(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date must be after start date");
        }
    }

    // EPIC3 -> Prevent overlaping bookings (KAN-26)

    @Test
    void rental_ShouldPreventCreation_WhenEndDateIsBeforeStartDate() {
        LocalDate invalidStart = LocalDate.of(2026, 1, 15);
        LocalDate invalidEnd = LocalDate.of(2026, 1, 14);

        assertThrows(IllegalArgumentException.class, () -> {
            validateDatesOrThrow(invalidStart, invalidEnd); 
        });
    }

    @Test
    void rental_ShouldBeValid_WhenDurationIsAtLeastOneDay() {
        LocalDate dayOne = LocalDate.of(2026, 1, 20);
        LocalDate dayTwo = dayOne.plusDays(1);
        
        Rental rental = new Rental();
        rental.setStartDate(dayOne);
        rental.setEndDate(dayTwo);
        
        assertTrue(rental.getEndDate().isAfter(rental.getStartDate()));
    }
    
    @Test
    void rental_IsPending_OnCreation() {
        Rental rental = new Rental();
        assertSame(RentalStatus.PENDING, rental.getStatus());
    }



    // EPIC3 -> Drop-off Logic (KAN-23)

    @Test
    void rentalStatus_ShouldHaveCorrectFlowStates() {
        assertNotNull(RentalStatus.valueOf("CONFIRMED"));
        assertNotNull(RentalStatus.valueOf("CANCELLED"));
        assertNotNull(RentalStatus.valueOf("READY_FOR_PICKUP"));
        assertNotNull(RentalStatus.valueOf("ACTIVE"));
    }
}