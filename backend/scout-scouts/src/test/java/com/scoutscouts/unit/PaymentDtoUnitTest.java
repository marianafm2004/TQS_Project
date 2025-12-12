package com.scoutscouts.unit;

import com.scoutscouts.web.dto.RentalDtos.RentalRequest;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PaymentDtoUnitTest {

    // --- EPIC 4: Payment DTO Tests ---

    @Test
    void rentalRequest_ShouldStorePaymentDetails() {
        RentalRequest req = new RentalRequest(
            1L, 
            java.time.LocalDate.now(), 
            java.time.LocalDate.now().plusDays(1), 
            "Notes", 
            "1234567812345678", 
            "12/30", 
            "123"
        );

        assertEquals("1234567812345678", req.cardNumber());
        assertEquals("12/30", req.cardExpiry());
        assertEquals("123", req.cardCvc());
    }
}