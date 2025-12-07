package com.scoutscouts.web;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemAvailability;
import com.scoutscouts.model.AvailabilityStatus;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/items/{itemId}/availability")
@CrossOrigin(origins = "*")
public class AvailabilityController {

    private final ItemRepository itemRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final AuthService authService;

    public AvailabilityController(ItemRepository itemRepo,
                                 ItemAvailabilityRepository availabilityRepo,
                                 AuthService authService) {
        this.itemRepo = itemRepo;
        this.availabilityRepo = availabilityRepo;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAvailability(@PathVariable Long itemId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        List<ItemAvailability> availabilities = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        List<Map<String, Object>> periods = availabilities.stream()
                .map(ia -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", ia.getId());
                    map.put("startDate", ia.getStartDate());
                    map.put("endDate", ia.getEndDate());
                    return map;
                })
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(periods);
    }

    @GetMapping("/check")
    public ResponseEntity<Boolean> checkAvailability(
            @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        List<ItemAvailability> availabilities = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        // Check if ALL dates in range are covered
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            final LocalDate checkDate = current;
            boolean dayAvailable = availabilities.stream()
                    .anyMatch(a -> !checkDate.isBefore(a.getStartDate()) && 
                                  !checkDate.isAfter(a.getEndDate()));
            
            if (!dayAvailable) {
                return ResponseEntity.ok(false);
            }
            current = current.plusDays(1);
        }
        
        return ResponseEntity.ok(true);
    }

    @PostMapping
    public ResponseEntity<Void> addAvailability(
            @PathVariable Long itemId,
            @RequestBody List<AvailabilityPeriod> periods,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        AppUser owner = authService.getUserOrThrow(userId);
        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }
        
        // Get existing periods
        List<ItemAvailability> existing = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        // Add new periods to list
        List<LocalDate[]> allPeriods = existing.stream()
                .map(a -> new LocalDate[]{a.getStartDate(), a.getEndDate()})
                .collect(Collectors.toList());
        
        for (AvailabilityPeriod period : periods) {
            if (period.startDate() == null || period.endDate() == null) {
                throw new IllegalArgumentException("Invalid date range");
            }
            if (period.endDate().isBefore(period.startDate())) {
                throw new IllegalArgumentException("End date must be after start date");
            }
            allPeriods.add(new LocalDate[]{period.startDate(), period.endDate()});
        }
        
        // Merge overlapping periods
        List<LocalDate[]> merged = mergeOverlappingPeriods(allPeriods);
        
        // Delete all existing and save merged
        availabilityRepo.deleteAll(existing);
        
        for (LocalDate[] period : merged) {
            ItemAvailability availability = new ItemAvailability(item, period[0], period[1]);
            availability.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(availability);
        }
        
        return ResponseEntity.ok().build();
    }

    @PostMapping("/block")
    public ResponseEntity<Void> blockDates(
            @PathVariable Long itemId,
            @RequestBody AvailabilityPeriod period,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        AppUser owner = authService.getUserOrThrow(userId);
        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }
        
        ItemAvailability block = new ItemAvailability(item, period.startDate(), period.endDate());
        block.setStatus(AvailabilityStatus.BLOCKED);
        availabilityRepo.save(block);
        
        return ResponseEntity.ok().build();
    }

    @PutMapping("/price")
    public ResponseEntity<Void> updatePrice(
            @PathVariable Long itemId,
            @RequestParam BigDecimal newPrice,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        AppUser owner = authService.getUserOrThrow(userId);
        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }

        item.setPricePerDay(newPrice);
        itemRepo.save(item);
        
        return ResponseEntity.ok().build();
    }

    // NEW: Remove specific dates (smart split)
    @DeleteMapping("/dates")
    public ResponseEntity<Void> removeDates(
            @PathVariable Long itemId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        if (!item.getOwner().getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        // TODO: Check for rentals in this date range
        
        // Get all existing periods
        List<ItemAvailability> existing = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        List<LocalDate[]> newPeriods = new ArrayList<>();
        
        for (ItemAvailability avail : existing) {
            LocalDate availStart = avail.getStartDate();
            LocalDate availEnd = avail.getEndDate();
            
            // Period doesn't overlap with removal range - keep it
            if (availEnd.isBefore(startDate) || availStart.isAfter(endDate)) {
                newPeriods.add(new LocalDate[]{availStart, availEnd});
                continue;
            }
            
            // Period partially overlaps - split it
            if (availStart.isBefore(startDate)) {
                // Keep the part before removal
                newPeriods.add(new LocalDate[]{availStart, startDate.minusDays(1)});
            }
            
            if (availEnd.isAfter(endDate)) {
                // Keep the part after removal
                newPeriods.add(new LocalDate[]{endDate.plusDays(1), availEnd});
            }
            
            // If period is completely inside removal range, don't add it (delete)
        }
        
        // Delete all existing and save new periods
        availabilityRepo.deleteAll(existing);
        
        for (LocalDate[] period : newPeriods) {
            ItemAvailability availability = new ItemAvailability(item, period[0], period[1]);
            availability.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(availability);
        }
        
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{periodId}")
    public ResponseEntity<?> deleteAvailability(
            @PathVariable Long itemId,
            @PathVariable Long periodId,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        if (!item.getOwner().getId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only owner can delete availability"));
        }
        
        ItemAvailability availability = availabilityRepo.findById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("Availability period not found"));
        
        availabilityRepo.delete(availability);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> clearAllAvailability(
            @PathVariable Long itemId,
            @RequestHeader("X-User-Id") Long userId) {
        
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));
        
        if (!item.getOwner().getId().equals(userId)) {
            throw new IllegalArgumentException("Only owner can manage availability");
        }
        
        List<ItemAvailability> availabilities = availabilityRepo
                .findByItemAndStatus(item, AvailabilityStatus.AVAILABLE);
        
        availabilityRepo.deleteAll(availabilities);
        return ResponseEntity.noContent().build();
    }

    // Helper: Merge overlapping periods
    private List<LocalDate[]> mergeOverlappingPeriods(List<LocalDate[]> periods) {
        if (periods.isEmpty()) return periods;
        
        // Sort by start date
        periods.sort(Comparator.comparing(p -> p[0]));
        
        List<LocalDate[]> merged = new ArrayList<>();
        LocalDate[] current = periods.get(0);
        
        for (int i = 1; i < periods.size(); i++) {
            LocalDate[] next = periods.get(i);
            
            // Check if overlapping or adjacent
            if (!next[0].isAfter(current[1].plusDays(1))) {
                // Merge: extend current end date if needed
                if (next[1].isAfter(current[1])) {
                    current[1] = next[1];
                }
            } else {
                // No overlap, add current and move to next
                merged.add(current);
                current = next;
            }
        }
        
        merged.add(current);
        return merged;
    }
}