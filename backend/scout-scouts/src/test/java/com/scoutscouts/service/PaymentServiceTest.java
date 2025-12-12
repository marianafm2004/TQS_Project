package com.scoutscouts.service;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PaymentServiceTest {

    private final PaymentService paymentService = new PaymentService();

    @Test
    void processPayment_ShouldSucceed_WhenCardHas16Digits() {
        // O teu código atual só quer saber se tem 16 dígitos, o resto passa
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
        // Testar lógica: cleanCardNum.length() < 16
        assertThrows(IllegalArgumentException.class, () -> 
            paymentService.processPayment("12345", "12/30", "123", BigDecimal.TEN));
    }
}