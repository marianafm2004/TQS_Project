package com.scoutscouts.web;

import com.scoutscouts.service.SearchService;
import com.scoutscouts.service.SearchServiceInterface;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/search")
@CrossOrigin(origins = "*")
public class SearchController {

    private final SearchServiceInterface searchService;

    public SearchController(SearchServiceInterface searchService) {
        this.searchService = searchService;
    }

    // Main endpoint to fetch items with optional filters
    // If no params are sent, it acts as "fetch all" (Wallapop home feed)
    @GetMapping("/items")
    public ResponseEntity<SearchDtos.SearchResponse> searchItems(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String searchTerm) {
        
        SearchDtos.SearchFilters filters = new SearchDtos.SearchFilters(
                categoryId, location, minPrice, maxPrice, startDate, endDate, searchTerm);
        
        List<ItemSummary> items = searchService.searchItems(filters);
        
        SearchDtos.SearchResponse response = new SearchDtos.SearchResponse(items, items.size(), filters);
        
        return ResponseEntity.ok(response);
    }
}
