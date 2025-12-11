package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SearchServiceImpl implements SearchServiceInterface {

    private final ItemRepository itemRepo;
    private final CategoryRepository categoryRepo;
    private final ItemImageRepository imageRepo;
    private final ItemAvailabilityRepository availabilityRepo;

    public SearchServiceImpl(ItemRepository itemRepo,
                            CategoryRepository categoryRepo,
                            ItemImageRepository imageRepo,
                            ItemAvailabilityRepository availabilityRepo) {
        this.itemRepo = itemRepo;
        this.categoryRepo = categoryRepo;
        this.imageRepo = imageRepo;
        this.availabilityRepo = availabilityRepo;
    }

    @Override
    public List<ItemSummary> searchItems(SearchDtos.SearchFilters filters) {
        // Get all visible items
        List<Item> allVisibleItems = itemRepo.findByStatusAndVisibleTrue(ItemStatus.AVAILABLE);
        
        // Apply filters
        return allVisibleItems.stream()
                .filter(item -> filterByCategory(item, filters.categoryId()))
                .filter(item -> filterByLocation(item, filters.location()))
                .filter(item -> filterByPrice(item, filters.minPrice(), filters.maxPrice()))
                .filter(item -> filterByAvailability(item, filters.startDate(), filters.endDate()))
                .filter(item -> filterBySearchTerm(item, filters.searchTerm()))
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .map(this::toItemSummary)
                .collect(Collectors.toList());
    }

    @Override
    public List<ItemSummary> getFeaturedItems(int limit) {
        return itemRepo.findAll().stream()
                .filter(item -> item.getStatus() == ItemStatus.AVAILABLE)
                .filter(Item::isVisible)
                .sorted((i1, i2) -> {
                    // Sort by featured first, then rating, then recency
                    if (i1.getAvgRating().compareTo(i2.getAvgRating()) != 0) {
                        return i2.getAvgRating().compareTo(i1.getAvgRating());
                    }
                    return i2.getCreatedAt().compareTo(i1.getCreatedAt());
                })
                .limit(Math.min(limit, 50))
                .map(this::toItemSummary)
                .collect(Collectors.toList());
    }

    @Override
    public List<ItemSummary> getRecentItems(int limit) {
        return itemRepo.findAll().stream()
                .filter(item -> item.getStatus() == ItemStatus.AVAILABLE)
                .filter(Item::isVisible)
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .limit(Math.min(limit, 100))
                .map(this::toItemSummary)
                .collect(Collectors.toList());
    }

    @Override
    public List<ItemSummary> getItemsByCategory(Long categoryId) {
        return itemRepo.findAll().stream()
                .filter(item -> item.getCategory() != null && 
                               item.getCategory().getId().equals(categoryId))
                .filter(item -> item.getStatus() == ItemStatus.AVAILABLE)
                .filter(Item::isVisible)
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .map(this::toItemSummary)
                .collect(Collectors.toList());
    }

    @Override
    public List<ItemSummary> getItemsByLocation(String location) {
        if (location == null || location.isBlank()) {
            return List.of();
        }
        
        return itemRepo.findAll().stream()
                .filter(item -> item.getLocation() != null && 
                               item.getLocation().toLowerCase().contains(location.toLowerCase()))
                .filter(item -> item.getStatus() == ItemStatus.AVAILABLE)
                .filter(Item::isVisible)
                .sorted(Comparator.comparing(Item::getCreatedAt).reversed())
                .map(this::toItemSummary)
                .collect(Collectors.toList());
    }

    // Private helper methods for filtering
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

    private boolean filterBySearchTerm(Item item, String searchTerm) {
        if (searchTerm == null || searchTerm.isBlank()) return true;
        
        String term = searchTerm.toLowerCase();
        return (item.getName() != null && item.getName().toLowerCase().contains(term)) ||
               (item.getDescription() != null && item.getDescription().toLowerCase().contains(term)) ||
               (item.getLocation() != null && item.getLocation().toLowerCase().contains(term));
    }

    private ItemSummary toItemSummary(Item item) {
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