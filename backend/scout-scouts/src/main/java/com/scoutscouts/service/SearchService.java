package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SearchService {

    private final ItemRepository itemRepo;
    private final CategoryRepository categoryRepo;
    private final ItemImageRepository imageRepo;
    private final ItemAvailabilityRepository availabilityRepo;

    public SearchService(ItemRepository itemRepo,
                        CategoryRepository categoryRepo,
                        ItemImageRepository imageRepo,
                        ItemAvailabilityRepository availabilityRepo) {
        this.itemRepo = itemRepo;
        this.categoryRepo = categoryRepo;
        this.imageRepo = imageRepo;
        this.availabilityRepo = availabilityRepo;
    }

    public List<ItemSummary> searchItems(SearchDtos.SearchFilters filters) {
        List<Item> allItems = itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE);
        
        return allItems.stream()
                .filter(item -> filterByCategory(item, filters.categoryId()))
                .filter(item -> filterByLocation(item, filters.location()))
                .filter(item -> filterByPrice(item, filters.minPrice(), filters.maxPrice()))
                .filter(item -> filterByAvailability(item, filters.startDate(), filters.endDate()))
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    private boolean filterByCategory(Item item, Long categoryId) {
        if (categoryId == null) return true;
        return item.getCategory() != null && item.getCategory().getId().equals(categoryId);
    }

    private boolean filterByLocation(Item item, String location) {
        if (location == null || location.isBlank()) return true;
        return item.getLocation() != null && 
               item.getLocation().toLowerCase().contains(location.toLowerCase());
    }

    private boolean filterByPrice(Item item, BigDecimal minPrice, BigDecimal maxPrice) {
        BigDecimal price = item.getPricePerDay();
        if (price == null) return false;
        
        if (minPrice != null && price.compareTo(minPrice) < 0) return false;
        if (maxPrice != null && price.compareTo(maxPrice) > 0) return false;
        
        return true;
    }

    private boolean filterByAvailability(Item item, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) return true;
        
        if (endDate.isBefore(startDate)) return false;
        
        List<ItemAvailability> conflicts = availabilityRepo.findConflictingPeriods(
                item, startDate, endDate);
        
        return conflicts.isEmpty();
    }

    private ItemSummary toSummary(Item item) {
        // Get main image
        String mainImageUrl = null;
        List<ItemImage> mainImages = imageRepo.findByItemAndIsMain(item, true);
        if (!mainImages.isEmpty()) {
            mainImageUrl = mainImages.get(0).getImageUrl();
        }
        
        // Check availability
        boolean isAvailable = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)
                .stream()
                .anyMatch(ia -> !ia.getEndDate().isBefore(LocalDate.now()));
        
        return new ItemSummary(
                item.getId(),
                item.getName(),
                item.getCategory() != null ? item.getCategory().getName() : null,
                item.getOwner().getFullName(),
                item.getLocation(),
                item.getPricePerDay(),
                item.getAvgRating() != null ? item.getAvgRating().doubleValue() : 0.0,
                item.getRatingCount(),
                item.getStatus(),
                mainImageUrl,
                isAvailable
        );
    }
}