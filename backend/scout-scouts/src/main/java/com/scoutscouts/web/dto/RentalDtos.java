package com.scoutscouts.web.dto;

import com.scoutscouts.model.RentalStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class RentalDtos {

    // Request inicial
    public record RentalRequest(
            Long itemId,
            LocalDate startDate,
            LocalDate endDate,
            String notes,
            String cardNumber,
            String cardExpiry,
            String cardCvc
    ) {}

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

    // Resumo para listas
    public record RentalSummary(
            Long id,
            Long itemId,
            String itemName,
            String itemImageUrl,
            Long ownerId,
            String ownerName,
            Long renterId,
            String renterName,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal dailyPrice,
            BigDecimal totalPrice,
            RentalStatus status,
            String renterNotes,
            String ownerNotes,
            Long cancelledBy
    ) {}

    // --- AQUI ESTAVA O PROBLEMA ---
    // Detalhes completos (Adicionei os campos em falta)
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
            
            // --- TIMESTAMPS CORRIGIDOS ---
            // Adicionei createdAt, updatedAt, completedAt e cancelledAt
            Instant createdAt,    // OBRIGATÓRIO para "Request Created"
            Instant updatedAt,    // Fallback geral
            Instant droppedOffAt,
            Instant pickedUpAt,
            Instant returnedAt,
            Instant completedAt,  // Para "Rental Completed"
            Instant cancelledAt,  // Para "Rental Cancelled"
            // -----------------------------
            
            String cancellationReason,
            int daysRented,
            boolean canReview,
            boolean canCancel,
            Long cancelledBy // Útil ter também quem cancelou nos detalhes
    ) {}

    public record RentalDecision(
            boolean approve,
            String notes,
            String cancellationReason
    ) {}
}