package com.scoutscouts.unit;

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
            "Notas Owner",
            null
        );

        assertEquals(50L, summary.id());
        assertEquals("Tenda Familiar", summary.itemName());
        assertEquals(BigDecimal.valueOf(100.00), summary.totalPrice());
        assertSame(RentalStatus.ACTIVE, summary.status());
    }



    // EPIC3 -> Drop-off Logic (KAN-23)

    @Test
    void testRentalDecision_Creation() {
        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(true, "Aprovado", null);

        assertTrue(decision.approve());
        assertEquals("Aprovado", decision.notes());
        assertNull(decision.cancellationReason());
    }

    @Test
    void testRentalDropOffRequest_Creation() {
        java.util.List<String> photos = java.util.List.of("url1", "url2");
        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Porta 4", photos);

        assertEquals("Porta 4", req.pickupInstructions());
        assertEquals(2, req.proofImageUrls().size());
    }

    @Test
    void testRentalPickupRequest_Creation() {
        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(true, "Sem problemas");

        assertTrue(req.confirmCondition());
        assertEquals("Sem problemas", req.reportIssueNotes());
    }



    // EPIC4 -> Transaction history for owners (KNA-31)

    @Test
    void rentalSummary_ShouldHandleFinancialPrecision() {
        BigDecimal price = new BigDecimal("199.99");
        
        RentalSummary transaction = new RentalSummary(
            1L, 1L, "Item", "img", 1L, "Owner", 2L, "Renter",
            LocalDate.now(), LocalDate.now(), 
            BigDecimal.TEN, 
            price, 
            RentalStatus.COMPLETED, 
            null, null, null
        );

        assertEquals(new BigDecimal("199.99"), transaction.totalPrice());
    }
}