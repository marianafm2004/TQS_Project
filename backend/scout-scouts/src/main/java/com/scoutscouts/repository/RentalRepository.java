package com.scoutscouts.repository;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.Rental;
import com.scoutscouts.model.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RentalRepository extends JpaRepository<Rental, Long> {
    
    List<Rental> findByRenter(AppUser renter);
    
    List<Rental> findByOwner(AppUser owner);
    
    List<Rental> findByItem(Item item);
    
    List<Rental> findByStatus(RentalStatus status);
    
    List<Rental> findByRenterAndStatus(AppUser renter, RentalStatus status);
    
    List<Rental> findByOwnerAndStatus(AppUser owner, RentalStatus status);
    
    List<Rental> findByItemAndStatus(Item item, RentalStatus status);
    
    // Find rentals that overlap with dates
    List<Rental> findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Item item, LocalDate endDate, LocalDate startDate);
    
    // Find active rentals (CONFIRMED or ACTIVE)
    List<Rental> findByItemAndStatusIn(Item item, List<RentalStatus> statuses);
    
    // Count rentals by status
    long countByStatus(RentalStatus status);
    
    // Count rentals by owner and status
    long countByOwnerAndStatus(AppUser owner, RentalStatus status);
    
    // Count rentals by renter and status  
    long countByRenterAndStatus(AppUser renter, RentalStatus status);
}