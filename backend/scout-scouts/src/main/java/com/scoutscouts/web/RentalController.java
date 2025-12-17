package com.scoutscouts.web;

import com.scoutscouts.service.RentalService;
import com.scoutscouts.web.dto.RentalDtos.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rentals")
@CrossOrigin(origins = "*")
public class RentalController {

    private final RentalService rentalService;

    public RentalController(RentalService rentalService) {
        this.rentalService = rentalService;
    }

    // Request a new rental
    @PostMapping
    public ResponseEntity<RentalDetails> createRental(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody RentalRequest request) {
        return ResponseEntity.ok(rentalService.createRentalRequest(userId, request));
    }

    // Owner approves/rejects rental
    @PutMapping("/{rentalId}/decision")
    public ResponseEntity<RentalDetails> decideRental(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId,
            @RequestBody RentalDecision decision) {
        return ResponseEntity.ok(rentalService.processRentalDecision(userId, rentalId, decision));
    }

    // --- NOVOS ENDPOINTS DE CUSTÓDIA ---

    // 1. Owner deixa o item (Drop-off)
    @PostMapping("/{rentalId}/drop-off")
    public ResponseEntity<RentalDetails> dropOffItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId,
            @RequestBody RentalDropOffRequest request) {
        return ResponseEntity.ok(rentalService.processDropOff(userId, rentalId, request));
    }

    @PostMapping("/{rentalId}/pickup")
    public ResponseEntity<RentalDetails> pickupItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId,
            @RequestBody RentalPickupRequest request) {
        return ResponseEntity.ok(rentalService.processPickup(userId, rentalId, request));
    }

    @PostMapping("/{rentalId}/return")
    public ResponseEntity<RentalDetails> returnItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId,
            @RequestBody RentalReturnRequest request) {
        return ResponseEntity.ok(rentalService.processReturn(userId, rentalId, request));
    }

    // 4. Owner finaliza o aluguer (permite review)
    @PostMapping("/{rentalId}/complete")
    public ResponseEntity<RentalDetails> completeRental(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId) {
    return ResponseEntity.ok(rentalService.completeRental(userId, rentalId));
}
    // -----------------------------------

    // Get my rentals (as a renter)
    @GetMapping("/renter")
    public ResponseEntity<List<RentalSummary>> getMyRentals(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(rentalService.getRentalsByRenter(userId));
    }

    // Get requests for my items (as an owner)
    @GetMapping("/owner")
    public ResponseEntity<List<RentalSummary>> getIncomingRequests(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(rentalService.getRentalsByOwner(userId));
    }

    // Get specific rental details
    @GetMapping("/{rentalId}")
    public ResponseEntity<RentalDetails> getRental(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long rentalId) {
        return ResponseEntity.ok(rentalService.getRentalDetails(userId, rentalId));
    }


    @GetMapping("/item/{itemId}/active")
    public ResponseEntity<List<RentalSummary>> getActiveRentalsByItem(
            @RequestHeader("X-User-Id") Long userId, // Mantido para verificação de autenticação
            @PathVariable Long itemId) {
        // Chamada ao novo método do Service
        return ResponseEntity.ok(rentalService.getActiveRentalsByItem(itemId));
    }


    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelRental(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId
    ) {
        try {
            rentalService.cancelRental(id, userId);
            return ResponseEntity.ok().body("{\"message\": \"Aluguer cancelado e reembolso processado com sucesso.\"}");
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
}