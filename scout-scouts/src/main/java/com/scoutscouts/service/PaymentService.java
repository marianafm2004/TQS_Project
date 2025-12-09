package com.scoutscouts.service;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
public class PaymentService {

    // Simula o processamento de pagamento
    public boolean processPayment(String cardNumber, String expiryDate, String cvc, BigDecimal amount) {
        // Lógica de simulação:
        // 1. Validar que os campos não estão vazios
        if (cardNumber == null || cardNumber.isBlank() || 
            expiryDate == null || expiryDate.isBlank() || 
            cvc == null || cvc.isBlank()) {
            throw new IllegalArgumentException("Invalid payment details");
        }

        // 2. Simular validação básica (ex: cartão deve ter 16 dígitos)
        String cleanCardNum = cardNumber.replaceAll("\\s+", "");
        if (cleanCardNum.length() < 16) {
            throw new IllegalArgumentException("Invalid card number");
        }

        // 3. Simular sucesso (podes adicionar logica de falha aleatória para testes)
        System.out.println("Processing payment of €" + amount + " for card ending in " + 
                           cleanCardNum.substring(cleanCardNum.length() - 4));
        
        return true; // Pagamento aceite
    }
}