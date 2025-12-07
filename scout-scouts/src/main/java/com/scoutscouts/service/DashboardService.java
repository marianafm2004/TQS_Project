package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.repository.ItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final RentalRepository rentalRepo;
    private final ItemRepository itemRepo;
    private final AuthService authService;

    public DashboardService(RentalRepository rentalRepo,
                           ItemRepository itemRepo,
                           AuthService authService) {
        this.rentalRepo = rentalRepo;
        this.itemRepo = itemRepo;
        this.authService = authService;
    }

    // Dashboard para renter
    public RenterDashboard getRenterDashboard(Long renterId) {
        AppUser renter = authService.getUserOrThrow(renterId);
        
        // Para agora, retornar dashboard vazio já que ainda não temos rentals
        // Quando tivermos o RentalService implementado, vamos buscar rentals reais
        
        return new RenterDashboard(
            List.of(), // pending
            List.of(), // approved  
            List.of(), // active
            List.of(), // completed
            List.of()  // cancelled
        );
    }

    // Dashboard para owner
    public OwnerDashboard getOwnerDashboard(Long ownerId) {
        AppUser owner = authService.getUserOrThrow(ownerId);
        
        // Retornar vazio por agora
        return new OwnerDashboard(
            List.of(), // pendingRequests
            List.of(), // activeRentals  
            List.of()  // rentalHistory
        );
    }

    // Inner classes for dashboard responses
    public record RenterDashboard(
            List<RentalSummary> pending,
            List<RentalSummary> approved,
            List<RentalSummary> active,
            List<RentalSummary> completed,
            List<RentalSummary> cancelled
    ) {}

    public record OwnerDashboard(
            List<RentalSummary> pendingRequests,
            List<RentalSummary> activeRentals,
            List<RentalSummary> rentalHistory
    ) {}

    // Simple summary for now - será preenchido quando tivermos rentals
    public record RentalSummary(
            Long id,
            String itemName,
            String status,
            LocalDate startDate,
            LocalDate endDate,
            String ownerName
    ) {}
}