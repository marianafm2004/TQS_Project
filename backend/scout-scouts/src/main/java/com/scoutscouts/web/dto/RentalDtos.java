package com.scoutscouts.web.dto;

import com.scoutscouts.model.RentalStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class RentalDtos {

    // Request inicial (Agora com dados de pagamento)
    public record RentalRequest(
            Long itemId,
            LocalDate startDate,
            LocalDate endDate,
            String notes,
            String cardNumber,
            String cardExpiry,
            String cardCvc
    ) {}

    // --- NOVOS DTOs DE CUSTÓDIA ---
    
    // Owner faz Drop-off
    public record RentalDropOffRequest(
            String pickupInstructions,
            List<String> proofImageUrls
    ) {}

    // Renter faz Pickup
    public record RentalPickupRequest(
            boolean confirmCondition,
            String reportIssueNotes
    ) {}

    // Renter faz Return
    public record RentalReturnRequest(
            String returnNotes,
            List<String> proofImageUrls
    ) {}
    // ------------------------------

    // Resumo para listas (Dashboard)
    public record RentalSummary(
            Long id,
            Long itemId,
            String itemName,
            String itemImageUrl,
            Long ownerId,
            String ownerName,
            // Campos adicionados para o Dashboard do Owner saber quem é o Renter
            Long renterId,
            String renterName,
            // -----------------------------------------------------------------
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal dailyPrice,
            BigDecimal totalPrice,
            RentalStatus status,
            String renterNotes,
            String ownerNotes
    ) {}

    // Detalhes completos (Usado no Modal de Detalhes)
    public record RentalDetails(
            Long id,
            Long itemId,
            String itemName,
            String itemDescription,
            String itemImageUrl,
            Long ownerId,
            String ownerName,
            String ownerPhone,
            String ownerEmail,
            Long renterId,
            String renterName,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal dailyPrice,
            BigDecimal totalPrice,
            RentalStatus status,
            String renterNotes,
            String ownerNotes,
            
            // Campos de Custódia
            String pickupInstructions,
            List<String> ownerHandoverProofImages,
            List<String> renterReturnProofImages,
            String returnNotes,
            boolean renterConfirmedCondition,
            
            // Timestamps de Eventos
            Instant droppedOffAt,
            Instant pickedUpAt,
            Instant returnedAt,
            
            String cancellationReason,
            int daysRented,
            boolean canReview,
            boolean canCancel
    ) {}

    public record RentalDecision(
            boolean approve,
            String notes,
            String cancellationReason
    ) {}
}