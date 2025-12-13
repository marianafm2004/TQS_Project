package com.scoutscouts.web.dto;

import com.scoutscouts.model.ItemStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ItemDtos {

    // Request for creating/updating an item
    public record ItemRequest(
            String name,
            String description,
            String location,
            String condition,
            BigDecimal pricePerDay,
            Long categoryId,
            String category,
            ItemStatus status,
            Boolean visible,
            List<String> imageUrls,
            List<AvailabilityPeriod> availabilityPeriods
    ) {
        
        // Se quiser validações, use construtor compacto:
        public ItemRequest {
            // Validações opcionais
            if (pricePerDay != null && pricePerDay.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Price must be positive");
            }
        }
    }
    
    public record AvailabilityPeriod(
            LocalDate startDate,
            LocalDate endDate
    ) {
        public AvailabilityPeriod {
            if (endDate.isBefore(startDate)) {
                throw new IllegalArgumentException("End date must be after start date");
            }
        }
    }

    public record ItemSummary(
            Long id,
            String name,
            String category,
            String ownerName,
            String location,
            BigDecimal pricePerDay,
            double avgRating,
            int ratingCount,
            ItemStatus status,
            String mainImageUrl,
            boolean isAvailable
    ) {}

    public record ItemDetails(
            Long id,
            String name,
            String description,
            String location,
            String condition,
            String category,
            Long ownerId,
            String ownerName,
            BigDecimal pricePerDay,
            double avgRating,
            int ratingCount,
            int totalRentals,
            ItemStatus status,
            Boolean visible,
            List<String> imageUrls,
            List<AvailabilityPeriod> availableDates
    ) {}

    public record ItemSummaryDto(
        Long id,
        String name,
        String categoryName,
        Double dailyRate,
        String mainImageUrl,
        String location,
        String ownerName,
        Double avgRating,
        Integer ratingCount,
        String status
    ) {}
}