package com.scoutscouts.unit.epic2;

import org.junit.jupiter.api.Test;

import com.scoutscouts.web.dto.RentalDtos.RentalRequest;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;
import com.scoutscouts.model.RentalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RentalDtoUnitTest {
    
    private final LocalDate startDate = LocalDate.of(2026, 11, 1);
    private final LocalDate endDate = LocalDate.of(2026, 11, 5);

    // EPIC3 -> Prevent overlaping bookings (KAN-26)
    @Test
    void testRentalRequest_CreationAndImmutability() {
        RentalRequest req = new RentalRequest(
            100L, 
            startDate, 
            endDate, 
            "Notas de Teste", 
            "1234567890123456", 
            "12/26", 
            "123"
        );

        assertEquals(100L, req.itemId());
        assertEquals(startDate, req.startDate());
        assertEquals(endDate, req.endDate());
        assertEquals("Notas de Teste", req.notes());

        assertNotNull(req.cardNumber()); 
    }

    // EPIC3 -> View ongoing and past rentals (KAN-25)
    @Test
    void testRentalSummary_CreationAndMapping() {
        RentalSummary summary = new RentalSummary(
            50L, 
            200L, 
            "Tenda Familiar", 
            "url_imagem.jpg", 
            10L, 
            "Owner Nome", 
            20L,
            "Renter Name",
            startDate, 
            endDate, 
            BigDecimal.valueOf(25.00), 
            BigDecimal.valueOf(100.00), 
            RentalStatus.ACTIVE, 
            "Notas Renter", 
            "Notas Owner"
        );

        assertEquals(50L, summary.id());
        assertEquals("Tenda Familiar", summary.itemName());
        assertEquals(BigDecimal.valueOf(100.00), summary.totalPrice());
        assertSame(RentalStatus.ACTIVE, summary.status());
    }
}