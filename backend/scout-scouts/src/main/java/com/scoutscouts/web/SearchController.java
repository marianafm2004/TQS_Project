package com.scoutscouts.web;

import com.scoutscouts.service.SearchService;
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
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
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
    
    // Optional: Endpoint for "Featured" or "Hot" items
    //@GetMapping("/featured")
    //public ResponseEntity<List<ItemSummary>> getFeaturedItems(@RequestParam(defaultValue = "10") int limit) {
    //   return ResponseEntity.ok(searchService.getFeaturedItems(limit));
    //}
}