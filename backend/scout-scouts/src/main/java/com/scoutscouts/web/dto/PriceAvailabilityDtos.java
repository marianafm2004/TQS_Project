package com.scoutscouts.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PriceAvailabilityDtos {

    public record PriceUpdateRequest(
            BigDecimal pricePerDay
    ) {}

    public record AvailabilityUpdateRequest(
            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record BulkAvailabilityRequest(
            java.util.List<AvailabilityUpdateRequest> periods
    ) {}

    public record AvailabilityCheckRequest(
            LocalDate startDate,
            LocalDate endDate
    ) {}

    public record AvailabilityCheckResponse(
            boolean available,
            BigDecimal totalPrice,
            String message
    ) {}
}