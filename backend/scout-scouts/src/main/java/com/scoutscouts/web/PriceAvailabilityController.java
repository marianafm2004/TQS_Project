package com.scoutscouts.web;

import com.scoutscouts.service.PriceAvailabilityService;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import com.scoutscouts.web.dto.PriceAvailabilityDtos;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/items/{itemId}/price-availability") // <-- MUDAR A ROTA
@CrossOrigin(origins = "*")
public class PriceAvailabilityController {

    private final PriceAvailabilityService priceAvailabilityService;

    public PriceAvailabilityController(PriceAvailabilityService priceAvailabilityService) {
        this.priceAvailabilityService = priceAvailabilityService;
    }

    // Update price
    @PutMapping("/price")
    public ResponseEntity<Void> updatePrice(
            @PathVariable Long itemId,
            @RequestBody PriceAvailabilityDtos.PriceUpdateRequest request,
            @RequestHeader("X-User-Id") Long userId) {
        
        priceAvailabilityService.updatePrice(userId, itemId, request.pricePerDay());
        return ResponseEntity.ok().build();
    }

    // Set availability periods (replace all)
    @PutMapping("/periods")
    public ResponseEntity<Void> setAvailability(
            @PathVariable Long itemId,
            @RequestBody List<AvailabilityPeriod> periods,
            @RequestHeader("X-User-Id") Long userId) {
        
        priceAvailabilityService.setAvailabilityPeriods(userId, itemId, periods);
        return ResponseEntity.ok().build();
    }

    // Add single availability period
    @PostMapping("/periods")
    public ResponseEntity<Void> addAvailability(
            @PathVariable Long itemId,
            @RequestBody AvailabilityPeriod period,
            @RequestHeader("X-User-Id") Long userId) {
        
        priceAvailabilityService.addAvailabilityPeriod(userId, itemId, period);
        return ResponseEntity.ok().build();
    }

    // Block dates - MUDAR PARA /block-dates
    @PostMapping("/block-dates")
    public ResponseEntity<Void> blockDates(
            @PathVariable Long itemId,
            @RequestBody AvailabilityPeriod period,
            @RequestHeader("X-User-Id") Long userId) {
        
        priceAvailabilityService.blockDates(userId, itemId, period);
        return ResponseEntity.ok().build();
    }

    // Get all availability periods
    @GetMapping("/periods")
    public ResponseEntity<List<AvailabilityPeriod>> getAvailability(
            @PathVariable Long itemId) {
        
        return ResponseEntity.ok(priceAvailabilityService.getAvailability(itemId));
    }

    // Check availability for specific dates
    @GetMapping("/check")
    public ResponseEntity<PriceAvailabilityDtos.AvailabilityCheckResponse> checkAvailability(
            @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        boolean available = priceAvailabilityService.checkAvailability(itemId, startDate, endDate);
        
        // Calculate total price if available
        BigDecimal totalPrice = null;
        String message = available ? "Available" : "Not available for the selected dates";
        
        if (available) {
            // In a real implementation, you would fetch the item and calculate price
            totalPrice = BigDecimal.ZERO; // Placeholder
        }
        
        return ResponseEntity.ok(new PriceAvailabilityDtos.AvailabilityCheckResponse(
                available, totalPrice, message));
    }
}