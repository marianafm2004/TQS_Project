package com.scoutscouts.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class SearchDtos {

    // Record for search filters
    public record SearchFilters(
            Long categoryId,
            String location,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            LocalDate startDate,
            LocalDate endDate,
            String searchTerm
    ) {}

    // Record for search response - IMPORTANTE: Usar List<ItemDtos.ItemSummary>
    public record SearchResponse(
            List<ItemDtos.ItemSummary> items,
            int totalCount,
            SearchFilters activeFilters
    ) {}
}