package com.scoutscouts.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {

    private final PaymentService paymentService = new PaymentService();

    @Test
    void processPayment_ShouldSucceed_WhenCardHas16Digits() {
        boolean result = paymentService.processPayment(
            "1234567812345678", "invalid-date", "000", BigDecimal.TEN
        );
        assertTrue(result);
    }

    @Test
    void processPayment_ShouldThrow_WhenFieldsAreNull() {
        assertThrows(IllegalArgumentException.class, () -> 
            paymentService.processPayment(null, "12/30", "123", BigDecimal.TEN));
    }

    @Test
    void processPayment_ShouldThrow_WhenCardNumberIsTooShort() {
        assertThrows(IllegalArgumentException.class, () -> 
            paymentService.processPayment("12345", "12/30", "123", BigDecimal.TEN));
    }
}