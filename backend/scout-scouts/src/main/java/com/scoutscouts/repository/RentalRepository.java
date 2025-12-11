package com.scoutscouts.repository;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.Rental;
import com.scoutscouts.model.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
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
    List<Rental> findByOwnerAndStatusIn(AppUser owner, Collection<RentalStatus> statuses);
    // Count rentals by status
    long countByStatus(RentalStatus status);
    
    // Count rentals by owner and status
    long countByOwnerAndStatus(AppUser owner, RentalStatus status);
    
    // Count rentals by renter and status  
    long countByRenterAndStatus(AppUser renter, RentalStatus status);

    List<Rental> findByItemOrderByCreatedAtDesc(Item item);

    boolean existsByItemAndStatusIsNotIn(Item item, Collection<RentalStatus> statusesToExclude);
    @Query("SELECT SUM(r.totalPrice) FROM Rental r WHERE r.status = :status")
    BigDecimal sumTotalPriceByStatus(@Param("status") RentalStatus status);

    // Soma por Dono (Owner Dashboard) - CORREÇÃO AQUI
    @Query("SELECT SUM(r.totalPrice) FROM Rental r WHERE r.owner.id = :ownerId AND r.status = :status")
    BigDecimal sumTotalPriceByOwnerAndStatus(@Param("ownerId") Long ownerId, @Param("status") RentalStatus status);
    
    // Contagem de alugueres concluídos de um dono
    long countByOwnerIdAndStatus(Long ownerId, RentalStatus status);

    @org.springframework.data.jpa.repository.Query("SELECT SUM(r.totalPrice) FROM Rental r WHERE r.status = :status")
    BigDecimal calculateOwnerRevenue(@org.springframework.data.repository.query.Param("status") RentalStatus status);

}