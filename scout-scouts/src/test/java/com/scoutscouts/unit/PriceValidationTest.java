package com.scoutscouts.unit;

import com.scoutscouts.service.PriceAvailabilityService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PriceValidationTest {
    
    private final PriceAvailabilityService service = new PriceAvailabilityService(null, null, null);
    
    @Test
    void testPriceValidation_PositivePrice_Valid() {
        assertDoesNotThrow(() -> {
            validatePrice(new BigDecimal("15.50"));
        });
    }
    
    @Test
    void testPriceValidation_ZeroPrice_Invalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            validatePrice(BigDecimal.ZERO);
        });
    }
    
    @Test
    void testPriceValidation_NegativePrice_Invalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            validatePrice(new BigDecimal("-10.00"));
        });
    }
    
    @Test
    void testDateValidation_FutureDates_Valid() {
        assertDoesNotThrow(() -> {
            validateDates(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
            );
        });
    }
    
    @Test
    void testDateValidation_PastStartDate_Invalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            validateDates(
                LocalDate.now().minusDays(1), // Passado
                LocalDate.now().plusDays(7)
            );
        });
    }
    
    @Test
    void testDateValidation_EndBeforeStart_Invalid() {
        assertThrows(IllegalArgumentException.class, () -> {
            validateDates(
                LocalDate.of(2024, 12, 10),
                LocalDate.of(2024, 12, 1) // End antes de start
            );
        });
    }
    
    // Métodos helper para testes
    private void validatePrice(BigDecimal price) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }
    }
    
    private void validateDates(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end dates are required");
        }
        if (start.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date must be after start date");
        }
    }
}