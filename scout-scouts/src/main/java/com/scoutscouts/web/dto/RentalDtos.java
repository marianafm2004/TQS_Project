package com.scoutscouts.web.dto;

import com.scoutscouts.model.RentalStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class RentalDtos {

    // Request inicial
    public record RentalRequest(
        Long itemId,
        LocalDate startDate,
        LocalDate endDate,
        String notes,
        // Novos campos para pagamento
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

    public record RentalSummary(
            Long id,
            Long itemId,
            String itemName,
            String itemImageUrl,
            Long ownerId,
            String ownerName,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal dailyPrice,
            BigDecimal totalPrice,
            RentalStatus status,
            String renterNotes,
            String ownerNotes
    ) {}

    // Detalhes completos (com novos campos de prova)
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
            
            // Novos campos
            String pickupInstructions,
            List<String> ownerHandoverProofImages,
            List<String> renterReturnProofImages,
            String returnNotes,
            boolean renterConfirmedCondition,
            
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