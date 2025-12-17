package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.web.dto.RentalDtos.*;

import jakarta.persistence.EntityNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.time.Instant; // Importante para as datas

@Service
@Transactional
public class RentalService {

    private final RentalRepository rentalRepo;
    private final ItemRepository itemRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final AuthService authService;
    private final PaymentService paymentService;

    private static final String ITEM_NOT_FOUND = "Item not found";
    private static final String RENTAL_NOT_FOUND = "Rental not found";
    private static final Logger logger = LoggerFactory.getLogger(RentalService.class);
    

    public RentalService(RentalRepository rentalRepo, 
                         ItemRepository itemRepo, 
                         ItemAvailabilityRepository availabilityRepo, 
                         AuthService authService,
                         PaymentService paymentService) {
        this.rentalRepo = rentalRepo;
        this.itemRepo = itemRepo;
        this.availabilityRepo = availabilityRepo;
        this.authService = authService;
        this.paymentService = paymentService;
    }

    public RentalDetails createRentalRequest(Long renterId, RentalRequest req) {
        AppUser renter = authService.getUserOrThrow(renterId);
        
        if (renter.getRole() != UserRole.RENTER) {
            throw new IllegalStateException("Only users with RENTER role can create rental requests");
        }

        Item item = itemRepo.findById(req.itemId())
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));

        if (item.getOwner().getId().equals(renterId)) {
            throw new IllegalArgumentException("You cannot rent your own item");
        }
        if (req.startDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }

        checkItemAvailability(item, req.startDate(), req.endDate());

        long days = ChronoUnit.DAYS.between(req.startDate(), req.endDate()) + 1;
        if (days < 1) days = 1;
        BigDecimal totalPrice = item.getPricePerDay().multiply(BigDecimal.valueOf(days));

        // Process Payment (Simulation)
        paymentService.processPayment(req.cardNumber(), req.cardExpiry(), req.cardCvc(), totalPrice);

        Rental rental = new Rental();
        rental.setItem(item);
        rental.setRenter(renter);
        rental.setOwner(item.getOwner());
        rental.setStartDate(req.startDate());
        rental.setEndDate(req.endDate());
        rental.setDailyPrice(item.getPricePerDay());
        rental.setTotalPrice(totalPrice);
        
        // Instant Booking: Immediately CONFIRMED
        rental.setStatus(RentalStatus.CONFIRMED);
        
        // As datas createdAt/updatedAt são geradas automaticamente pelo JPA (@CreationTimestamp),
        // mas o objeto rental em memória ainda não as tem até ao save e flush.
        rental = rentalRepo.save(rental);

        rejectOverlappingPendings(rental);

        return toDetails(rental);
    }

    public RentalDetails processRentalDecision(Long userId, Long rentalId, RentalDecision decision) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));
        
        if (!rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Only the owner can manage this request");
        }

        if (rental.getStatus() == RentalStatus.CONFIRMED && !decision.approve()) {
             rental.setStatus(RentalStatus.CANCELLED);
             rental.setCancelledAt(Instant.now()); // Set timestamp
             rental.setCancelledBy(userId);
             rentalRepo.save(rental);
             return toDetails(rental);
        }

        if (rental.getStatus() == RentalStatus.PENDING) {
            if (decision.approve()) {
                checkItemAvailability(rental.getItem(), rental.getStartDate(), rental.getEndDate());
                rental.setStatus(RentalStatus.CONFIRMED);
                rejectOverlappingPendings(rental);
            } else {
                rental.setStatus(RentalStatus.CANCELLED);
                rental.setCancelledAt(Instant.now()); // Set timestamp
                rental.setCancelledBy(userId);
            }
            rentalRepo.save(rental);
        }
        
        return toDetails(rental);
    }

    // --- CUSTODY CHAIN METHODS ---

    public RentalDetails processDropOff(Long userId, Long rentalId, RentalDropOffRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));

        if (!rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Only owner can drop-off item");
        }

        if (rental.getStatus() != RentalStatus.CONFIRMED) {
            throw new IllegalStateException("Rental must be CONFIRMED before drop-off");
        }

        if (req.proofImageUrls() == null || req.proofImageUrls().isEmpty()) {
            throw new IllegalArgumentException("Proof photos are required for drop-off");
        }

        rental.setOwnerHandoverProofImages(req.proofImageUrls());
        rental.setPickupInstructions(req.pickupInstructions());
        rental.setStatus(RentalStatus.READY_FOR_PICKUP);
        rental.setDroppedOffAt(Instant.now());

        rentalRepo.save(rental);
        return toDetails(rental);
    }

    public RentalDetails processPickup(Long userId, Long rentalId, RentalPickupRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));

        if (!rental.getRenter().getId().equals(userId)) {
            throw new IllegalStateException("Only renter can pickup item");
        }

        if (rental.getStatus() != RentalStatus.READY_FOR_PICKUP) {
            throw new IllegalStateException("Item is not ready for pickup yet");
        }

        if (req.confirmCondition()) {
            rental.setRenterConfirmedCondition(true);
            rental.setStatus(RentalStatus.ACTIVE);
            rental.setPickedUpAt(Instant.now());
        } else {
            rental.setRenterConfirmedCondition(false);
            rental.setStatus(RentalStatus.DISPUTED);
        }

        rentalRepo.save(rental);
        return toDetails(rental);
    }

    public RentalDetails processReturn(Long userId, Long rentalId, RentalReturnRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));

        if (!rental.getRenter().getId().equals(userId)) {
            throw new IllegalStateException("Only renter can return item");
        }

        if (rental.getStatus() != RentalStatus.ACTIVE) {
            throw new IllegalStateException("Rental is not active");
        }

        if (req.proofImageUrls() == null || req.proofImageUrls().isEmpty()) {
            throw new IllegalArgumentException("Proof photos are required for return");
        }

        rental.setRenterReturnProofImages(req.proofImageUrls());
        rental.setReturnNotes(req.returnNotes());
        rental.setStatus(RentalStatus.RETURNED);
        rental.setReturnedAt(Instant.now());

        rentalRepo.save(rental);
        return toDetails(rental);
    }

    public RentalDetails completeRental(Long userId, Long rentalId) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));

        if (!rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Only the owner can complete the rental.");
        }

        if (rental.getStatus() != RentalStatus.RETURNED) {
            throw new IllegalStateException("Rental must be RETURNED before completion.");
        }
        
        // 1. Update Status & Timestamp
        rental.setStatus(RentalStatus.COMPLETED);
        rental.setCompletedAt(Instant.now()); // Set timestamp
        rentalRepo.save(rental);
        
        // 2. Increment Total Rentals Counter on Item
        Item item = rental.getItem();
        item.setTotalRentals(item.getTotalRentals() + 1);
        itemRepo.save(item); 

        return toDetails(rental);
    }

    // --- HELPERS & QUERIES ---

    public List<RentalSummary> getActiveRentalsByOwner(Long ownerId) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        
        List<RentalStatus> activeStatuses = List.of(
            RentalStatus.CONFIRMED,
            RentalStatus.READY_FOR_PICKUP,
            RentalStatus.ACTIVE,
            RentalStatus.RETURNED
        );
        
        return rentalRepo.findByOwnerAndStatusIn(owner, activeStatuses).stream()
                .sorted(Comparator.comparing(Rental::getStartDate))
                .map(this::toSummary)
                .toList();
    }

    private void rejectOverlappingPendings(Rental approvedRental) {
        List<Rental> overlaps = rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                approvedRental.getItem(), 
                approvedRental.getEndDate(), 
                approvedRental.getStartDate());

        for (Rental other : overlaps) {
            if (other.getId().equals(approvedRental.getId())) continue;
            if (other.getStatus() == RentalStatus.PENDING) {
                other.setStatus(RentalStatus.CANCELLED);
                other.setCancelledAt(Instant.now()); // Timestamp
                other.setCancelledBy(approvedRental.getOwner().getId()); // Sistema ou Owner cancelou indiretamente
                rentalRepo.save(other);
            }
        }
    }

    private void checkItemAvailability(Item item, LocalDate startDate, LocalDate endDate) {
        List<ItemAvailability> blockedPeriods = availabilityRepo.findConflictingPeriods(item, startDate, endDate);
        
        if (!blockedPeriods.isEmpty()) {
            throw new IllegalStateException("Item is manually blocked by the owner for these dates: " + startDate + " to " + endDate);
        }
        
        List<Rental> overlapRentals = rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                item, endDate, startDate);
        
        boolean hasConfirmedOverlap = overlapRentals.stream()
                .anyMatch(r -> r.getStatus() == RentalStatus.CONFIRMED || 
                               r.getStatus() == RentalStatus.ACTIVE || 
                               r.getStatus() == RentalStatus.READY_FOR_PICKUP);
        
        if (hasConfirmedOverlap) {
            throw new IllegalStateException("Item is already booked by another user for these dates");
        }
    }

    public List<RentalSummary> getRentalsByRenter(Long renterId) {
        AppUser renter = authService.getUserOrThrow(renterId);
        return rentalRepo.findByRenter(renter).stream()
                .sorted(Comparator.comparing(Rental::getCreatedAt).reversed())
                .map(this::toSummary)
                .toList();
    }

    public List<RentalSummary> getRentalsByOwner(Long ownerId) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        return rentalRepo.findByOwner(owner).stream()
                .sorted(Comparator.comparing(Rental::getCreatedAt).reversed())
                .map(this::toSummary)
                .toList();
    }

    public RentalDetails getRentalDetails(Long userId, Long rentalId) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException(RENTAL_NOT_FOUND));

        if (!rental.getRenter().getId().equals(userId) && !rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("You are not authorized to access this rental");
        }

        return toDetails(rental);
    }

    public List<RentalSummary> getActiveRentalsByItem(Long itemId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        
        List<RentalStatus> activeStatuses = List.of(
            RentalStatus.CONFIRMED,
            RentalStatus.READY_FOR_PICKUP,
            RentalStatus.ACTIVE
        );
        
        return rentalRepo.findByItemAndStatusIn(item, activeStatuses).stream()
                .sorted(Comparator.comparing(Rental::getStartDate))
                .map(this::toSummary)
                .toList();
    }
    
    @Transactional
    public void cancelRental(Long rentalId, Long userId) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new EntityNotFoundException("Rental not found"));

        if (!rental.getRenter().getId().equals(userId) && !rental.getItem().getOwner().getId().equals(userId)) {
            throw new IllegalArgumentException("Não tens permissão para cancelar este aluguer.");
        }

        if (rental.getStatus() == RentalStatus.CANCELLED || rental.getStatus() == RentalStatus.COMPLETED) {
            throw new IllegalArgumentException("Este aluguer já foi finalizado ou cancelado.");
        }

        if (rental.getStatus() == RentalStatus.CONFIRMED) {
            LocalDateTime itemStartDate = rental.getStartDate().atStartOfDay();
            LocalDateTime deadline = itemStartDate.minusHours(24);

            if (LocalDateTime.now().isAfter(deadline)) {
                throw new IllegalStateException("Já não é possível cancelar. O cancelamento só é permitido até 24 horas antes do início.");
            }
        }

        if (rental.getStatus() == RentalStatus.CONFIRMED) {
            logger.info("A processar reembolso para o Rental ID: {}", rentalId);
        }

        rental.setStatus(RentalStatus.CANCELLED);
        rental.setCancelledAt(Instant.now()); 
        rental.setCancelledBy(userId); 
        
        rentalRepo.save(rental);
        logger.info("Rental {} cancelado pelo utilizador {}", rentalId, userId);
    }

    public java.util.List<com.scoutscouts.web.dto.RentalDtos.RentalSummary> getAllRentalsByItem(Long itemId) {
        com.scoutscouts.model.Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        
        return rentalRepo.findByItemOrderByCreatedAtDesc(item).stream()
                .map(this::toSummary)
                .toList();
    }

    private RentalSummary toSummary(Rental r) {
        return new RentalSummary(
            r.getId(),
            r.getItem().getId(),
            r.getItem().getName(),
            r.getItem().getImageUrl(),
            r.getOwner().getId(),
            r.getOwner().getFullName(),
            r.getRenter().getId(),
            r.getRenter().getFullName(),
            r.getStartDate(),
            r.getEndDate(),
            r.getDailyPrice(),
            r.getTotalPrice(),
            r.getStatus(),
            null,
            null,
            r.getCancelledBy()
        );
    }

    private RentalDetails toDetails(Rental r) {
        long days = ChronoUnit.DAYS.between(r.getStartDate(), r.getEndDate()) + 1;
        return new RentalDetails(
            r.getId(),
            r.getItem().getId(),
            r.getItem().getName(),
            r.getItem().getDescription(),
            r.getItem().getImageUrl(),
            r.getOwner().getId(),
            r.getOwner().getFullName(),
            r.getOwner().getEmail(),
            r.getOwner().getEmail(),
            r.getRenter().getId(),
            r.getRenter().getFullName(),
            r.getStartDate(),
            r.getEndDate(),
            r.getDailyPrice(),
            r.getTotalPrice(),
            r.getStatus(),
            null,
            null,
            r.getPickupInstructions(),
            r.getOwnerHandoverProofImages(),
            r.getRenterReturnProofImages(),
            r.getReturnNotes(),
            r.isRenterConfirmedCondition(),
            
            r.getCreatedAt(),    
            r.getUpdatedAt(),
            r.getDroppedOffAt(),  
            r.getPickedUpAt(),    
            r.getReturnedAt(),    
            r.getCompletedAt(),   
            r.getCancelledAt(),   

            null, 
            (int) days,
            r.getStatus() == RentalStatus.COMPLETED,
            r.getStatus() == RentalStatus.PENDING || r.getStatus() == RentalStatus.CONFIRMED,
            r.getCancelledBy()
        );
    }
}