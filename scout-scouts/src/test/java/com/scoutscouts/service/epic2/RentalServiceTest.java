package com.scoutscouts.service.epic2;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.PaymentService;
import com.scoutscouts.repository.ItemAvailabilityRepository;
import com.scoutscouts.web.dto.RentalDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class RentalServiceTest {

    private final RentalRepository rentalRepo;
    private final ItemRepository itemRepo;
    private final ItemAvailabilityRepository availabilityRepo;
    private final AuthService authService;
    private final PaymentService paymentService;

    public RentalServiceTest(RentalRepository rentalRepo, 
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
        
        // 1. Validar Role (Só Renters)
        if (renter.getRole() != UserRole.RENTER) {
            throw new IllegalStateException("Only users with RENTER role can create rental requests");
        }

        Item item = itemRepo.findById(req.itemId())
                .orElseThrow(() -> new IllegalArgumentException("Item not found"));

        // 2. Validar Propriedade e Datas
        if (item.getOwner().getId().equals(renterId)) {
            throw new IllegalArgumentException("You cannot rent your own item");
        }
        if (req.startDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past");
        }
        if (req.endDate().isBefore(req.startDate())) {
            throw new IllegalArgumentException("End date must be after start date");
        }

        // 3. Verificar Disponibilidade (A lógica de Overlap está aqui)
        checkItemAvailability(item, req.startDate(), req.endDate());

        // 4. Calcular Preço
        long days = ChronoUnit.DAYS.between(req.startDate(), req.endDate()) + 1;
        if (days < 1) days = 1;
        BigDecimal totalPrice = item.getPricePerDay().multiply(BigDecimal.valueOf(days));

        // 5. PROCESSAR PAGAMENTO (Simulação)
        paymentService.processPayment(req.cardNumber(), req.cardExpiry(), req.cardCvc(), totalPrice);

        // 6. Criar e Salvar Aluguer
        Rental rental = new Rental();
        rental.setItem(item);
        rental.setRenter(renter);
        rental.setOwner(item.getOwner());
        rental.setStartDate(req.startDate());
        rental.setEndDate(req.endDate());
        rental.setDailyPrice(item.getPricePerDay());
        rental.setTotalPrice(totalPrice);
        
        // Instant Booking: Fica logo CONFIRMED porque já pagou
        rental.setStatus(RentalStatus.CONFIRMED);
        
        rentalRepo.save(rental); // <-- Salva (mockado para retornar ID no teste)

        // 7. Limpar Agenda (Cancela pedidos PENDING que colidam)
        rejectOverlappingPendings(rental);

        return toDetails(rental);
    }

    // --- MÉTODOS DE DECISÃO MANUAL (Fallback/Admin) ---

    public RentalDetails processRentalDecision(Long userId, Long rentalId, RentalDecision decision) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));
        
        if (!rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Only the owner can manage this request");
        }

        // Se já está CONFIRMED, o Owner só pode cancelar (reembolso)
        if (rental.getStatus() == RentalStatus.CONFIRMED && !decision.approve()) {
             rental.setStatus(RentalStatus.CANCELLED);
             // Aqui entraria a lógica de reembolso
             rentalRepo.save(rental);
             return toDetails(rental);
        }

        // Lógica para pedidos PENDING antigos (se existirem)
        if (rental.getStatus() == RentalStatus.PENDING) {
            if (decision.approve()) {
                checkItemAvailability(rental.getItem(), rental.getStartDate(), rental.getEndDate());
                rental.setStatus(RentalStatus.CONFIRMED);
                rejectOverlappingPendings(rental);
            } else {
                rental.setStatus(RentalStatus.CANCELLED);
            }
            rentalRepo.save(rental);
        }
        
        return toDetails(rental);
    }

    // --- MÉTODOS DE CUSTÓDIA DIGITAL (Drop-off / Pickup / Return) ---

    public RentalDetails processDropOff(Long userId, Long rentalId, RentalDropOffRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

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

        rentalRepo.save(rental);
        return toDetails(rental);
    }

    public RentalDetails processPickup(Long userId, Long rentalId, RentalPickupRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

        if (!rental.getRenter().getId().equals(userId)) {
            throw new IllegalStateException("Only renter can pickup item");
        }

        if (rental.getStatus() != RentalStatus.READY_FOR_PICKUP) {
            throw new IllegalStateException("Item is not ready for pickup yet");
        }

        if (req.confirmCondition()) {
            rental.setRenterConfirmedCondition(true);
            rental.setStatus(RentalStatus.ACTIVE); // Começa o período de uso
        } else {
            rental.setRenterConfirmedCondition(false);
            rental.setStatus(RentalStatus.DISPUTED);
        }

        rentalRepo.save(rental);
        return toDetails(rental);
    }

    public RentalDetails processReturn(Long userId, Long rentalId, RentalReturnRequest req) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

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

        rentalRepo.save(rental);
        return toDetails(rental);
    }

// Inside RentalService.java

    public RentalDetails completeRental(Long userId, Long rentalId) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

        if (!rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Only the owner can complete the rental.");
        }

        if (rental.getStatus() != RentalStatus.RETURNED) {
            throw new IllegalStateException("Rental must be RETURNED before completion.");
        }
        
        // 1. Mudar Status do Rental
        rental.setStatus(RentalStatus.COMPLETED);
        rentalRepo.save(rental);
        
        // 2. LOGICA NOVA: Incrementar o contador do Item (totalRentals)
        Item item = rental.getItem();
        item.setTotalRentals(item.getTotalRentals() + 1);
        itemRepo.save(item); 

        return toDetails(rental);
    }

    private void rejectOverlappingPendings(Rental approvedRental) {
        // Usa o método real do repositório
        List<Rental> overlaps = rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                approvedRental.getItem(), 
                approvedRental.getEndDate(), 
                approvedRental.getStartDate());

        for (Rental other : overlaps) {
            if (other.getId().equals(approvedRental.getId())) continue;
            
            // Cancela qualquer outro pedido PENDING que colida
            if (other.getStatus() == RentalStatus.PENDING) {
                other.setStatus(RentalStatus.CANCELLED);
                rentalRepo.save(other);
            }
        }
    }

    private void checkItemAvailability(Item item, LocalDate startDate, LocalDate endDate) {
        // 1. Verificar bloqueios manuais do Owner
        List<ItemAvailability> conflicts = availabilityRepo.findConflictingPeriods(item, startDate, endDate);
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Item is blocked or unavailable for these dates");
        }

        // 2. Verificar outros alugueres já confirmados ou em curso
        List<Rental> overlapRentals = rentalRepo.findByItemAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                item, endDate, startDate);
        
        boolean hasConfirmedOverlap = overlapRentals.stream()
                .anyMatch(r -> r.getStatus() == RentalStatus.CONFIRMED || 
                               r.getStatus() == RentalStatus.ACTIVE || 
                               r.getStatus() == RentalStatus.READY_FOR_PICKUP);
        
        if (hasConfirmedOverlap) {
            throw new IllegalStateException("Item is already booked by another user for these dates");
        }

        // 3. Verificar se o Owner definiu estas datas como disponíveis
        List<ItemAvailability> availablePeriods = availabilityRepo.findAvailablePeriods(item, startDate, endDate);
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            boolean dayIsCovered = false;
            for (ItemAvailability period : availablePeriods) {
                if (!current.isBefore(period.getStartDate()) && !current.isAfter(period.getEndDate())) {
                    dayIsCovered = true;
                    break;
                }
            }
            if (!dayIsCovered) {
                throw new IllegalStateException("Item is not marked as available by the owner on: " + current);
            }
            current = current.plusDays(1);
        }
    }

    // --- GETTERS & MAPPERS ---

    public List<RentalSummary> getRentalsByRenter(Long renterId) {
        AppUser renter = authService.getUserOrThrow(renterId);
        return rentalRepo.findByRenter(renter).stream()
                .sorted(Comparator.comparing(Rental::getCreatedAt).reversed())
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public List<RentalSummary> getRentalsByOwner(Long ownerId) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        return rentalRepo.findByOwner(owner).stream()
                .sorted(Comparator.comparing(Rental::getCreatedAt).reversed())
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public RentalDetails getRentalDetails(Long userId, Long rentalId) {
        Rental rental = rentalRepo.findById(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

        if (!rental.getRenter().getId().equals(userId) && !rental.getOwner().getId().equals(userId)) {
            throw new IllegalStateException("Not authorized to view this rental");
        }

        return toDetails(rental);
    }
    
    private RentalSummary toSummary(Rental r) {
        return new RentalSummary(
            r.getId(),
            r.getItem().getId(),
            r.getItem().getName(),
            r.getItem().getImageUrl(),
            r.getOwner().getId(),
            r.getOwner().getFullName(),
            r.getStartDate(),
            r.getEndDate(),
            r.getDailyPrice(),
            r.getTotalPrice(),
            r.getStatus(),
            null,
            null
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
            null,
            (int) days,
            r.getStatus() == RentalStatus.COMPLETED,
            r.getStatus() == RentalStatus.PENDING || r.getStatus() == RentalStatus.CONFIRMED
        );
    }
}