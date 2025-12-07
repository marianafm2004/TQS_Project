package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import com.scoutscouts.web.dto.PriceAvailabilityDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PriceAvailabilityService {

    private final ItemRepository itemRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final AuthService authService;

    public PriceAvailabilityService(ItemRepository itemRepo,
                                   ItemAvailabilityRepository availabilityRepo,
                                   AuthService authService) {
        this.itemRepo = itemRepo;
        this.availabilityRepo = availabilityRepo;
        this.authService = authService;
    }

    public void updatePrice(Long ownerId, Long itemId, BigDecimal newPrice) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }

        item.setPricePerDay(newPrice);
        itemRepo.save(item);
    }

    public void setAvailabilityPeriods(Long ownerId, Long itemId, 
                                      List<AvailabilityPeriod> periods) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        // Clear existing availability
        availabilityRepo.deleteByItem(item);

        // Add new periods
        for (AvailabilityPeriod period : periods) {
            validatePeriod(period);
            
            ItemAvailability availability = new ItemAvailability(
                item, period.startDate(), period.endDate());
            availability.setStatus(AvailabilityStatus.AVAILABLE);
            availabilityRepo.save(availability);
        }
    }

    public void addAvailabilityPeriod(Long ownerId, Long itemId, AvailabilityPeriod period) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        validatePeriod(period);
        
        // Check for overlapping periods
        List<ItemAvailability> conflicts = availabilityRepo.findConflictingPeriods(
                item, period.startDate(), period.endDate());
        
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Period overlaps with existing availability");
        }

        ItemAvailability availability = new ItemAvailability(
            item, period.startDate(), period.endDate());
        availability.setStatus(AvailabilityStatus.AVAILABLE);
        availabilityRepo.save(availability);
    }

    public void blockDates(Long ownerId, Long itemId, AvailabilityPeriod period) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        if (!item.getOwner().getId().equals(owner.getId())) {
            throw new IllegalStateException("Not your item");
        }

        validatePeriod(period);
        
        // Check for existing bookings
        List<ItemAvailability> conflicts = availabilityRepo.findConflictingPeriods(
                item, period.startDate(), period.endDate());
        
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Cannot block dates that are already booked");
        }

        ItemAvailability block = new ItemAvailability(
            item, period.startDate(), period.endDate());
        block.setStatus(AvailabilityStatus.BLOCKED);
        availabilityRepo.save(block);
    }

    public List<AvailabilityPeriod> getAvailability(Long itemId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        return availabilityRepo.findByItemAndStatus(item, AvailabilityStatus.AVAILABLE)
                .stream()
                .map(ia -> new AvailabilityPeriod(ia.getStartDate(), ia.getEndDate()))
                .collect(Collectors.toList());
    }

    public boolean checkAvailability(Long itemId, LocalDate startDate, LocalDate endDate) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        List<ItemAvailability> conflicts = availabilityRepo.findConflictingPeriods(
                item, startDate, endDate);
        
        return conflicts.isEmpty();
    }

    private void validatePeriod(AvailabilityPeriod period) {
        if (period.startDate() == null || period.endDate() == null) {
            throw new IllegalArgumentException("Start and end dates are required");
        }
        if (period.startDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        if (period.endDate().isBefore(period.startDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }
    }
}