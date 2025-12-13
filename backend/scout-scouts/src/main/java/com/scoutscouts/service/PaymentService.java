package com.scoutscouts.service;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;

import org.slf4j.Logger;         
import org.slf4j.LoggerFactory;

@Service
public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(SearchService.class);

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
        logger.info("Processing payment of €{} for card ending in {}", amount, cleanCardNum.substring(cleanCardNum.length() - 4));
        return true; // Pagamento aceite
    }
}