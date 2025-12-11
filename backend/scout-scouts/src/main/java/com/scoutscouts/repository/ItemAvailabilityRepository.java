package com.scoutscouts.repository;

import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemAvailability;
import com.scoutscouts.model.AvailabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ItemAvailabilityRepository extends JpaRepository<ItemAvailability, Long> {
    
    List<ItemAvailability> findByItem(Item item);
    
    List<ItemAvailability> findByItemAndStatus(Item item, AvailabilityStatus status);
    
    @Query("SELECT ia FROM ItemAvailability ia WHERE ia.item = :item " +
           "AND ia.status = 'AVAILABLE' " +
           "AND ia.startDate <= :endDate " +
           "AND ia.endDate >= :startDate")
    List<ItemAvailability> findAvailablePeriods(
            @Param("item") Item item,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    @Query("SELECT ia FROM ItemAvailability ia WHERE ia.item = :item " +
           "AND ia.status IN ('BOOKED', 'BLOCKED') " +
           "AND ia.startDate <= :endDate " +
           "AND ia.endDate >= :startDate")
    List<ItemAvailability> findConflictingPeriods(
            @Param("item") Item item,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
    
    void deleteByItem(Item item);
}