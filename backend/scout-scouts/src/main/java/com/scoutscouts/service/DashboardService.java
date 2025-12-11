package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.RentalRepository;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.AdminDtos.AdminStats;
import com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory;
import com.scoutscouts.web.dto.RentalDtos;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final RentalRepository rentalRepo;
    private final ItemRepository itemRepository;
    private final AppUserRepository userRepo;
    private final AuthService authService;
    private final RentalService rentalService; 

    public DashboardService(RentalRepository rentalRepo,
                            ItemRepository itemRepository,
                            AppUserRepository userRepo,
                            AuthService authService,
                            RentalService rentalService) { 
        this.rentalRepo = rentalRepo;
        this.itemRepository = itemRepository;
        this.userRepo = userRepo;
        this.authService = authService;
        this.rentalService = rentalService;
    }

    // --- 1. ESTATÍSTICAS GLOBAIS PARA ADMIN ---

    public AdminStats getAdminStats(Long userId) {
        authService.verifyAdmin(userId); 

        // 1. Contagens de Entidades
        long totalUsers = userRepo.count();
        long totalOwners = userRepo.countByRole(UserRole.OWNER);
        long totalItems = itemRepository.count();
        long totalRentals = rentalRepo.count();

        // 2. Contagens de Alugueres por Estado
        long completedRentals = rentalRepo.countByStatus(RentalStatus.COMPLETED);
        long activeRentals = rentalRepo.countByStatus(RentalStatus.ACTIVE);
        long disputedRentals = rentalRepo.countByStatus(RentalStatus.DISPUTED);
        
        // 3. Métrica Agregada: Média de Ratings da Plataforma
        List<BigDecimal> allUserRatings = userRepo.findAll().stream()
            .map(AppUser::getAvgRating)
            .filter(r -> r != null && r.compareTo(BigDecimal.ZERO) > 0)
            .collect(Collectors.toList());

        BigDecimal sumRatings = allUserRatings.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgRatingPlatform = BigDecimal.ZERO;
        long ratedUsers = allUserRatings.size();

        if (ratedUsers > 0) {
            avgRatingPlatform = sumRatings.divide(BigDecimal.valueOf(ratedUsers), 2, RoundingMode.HALF_UP);
        }
        
        // 4. CORREÇÃO DE RECEITA: Somar TotalPrice APENAS dos alugueres COMPLETOS
        
        BigDecimal totalGrossCompleted = rentalRepo.sumTotalPriceByStatus(RentalStatus.COMPLETED);
        
        // Se a soma for null (se não houver alugueres concluídos), use zero
        if (totalGrossCompleted == null) {
            totalGrossCompleted = BigDecimal.ZERO;
        }

        // Calcula 10% de comissão
        BigDecimal totalRevenueSimulated = totalGrossCompleted.multiply(BigDecimal.valueOf(0.10)).setScale(2, RoundingMode.HALF_UP);


        return new AdminStats(
            totalUsers,
            totalOwners,
            totalItems,
            totalRentals,
            completedRentals,
            activeRentals,
            disputedRentals,
            avgRatingPlatform,
            totalRevenueSimulated
        );
    }
    
    // --- 2. HISTÓRICO DE ALUGUER POR ITEM (PARA ADMIN) ---

    public ItemRentalsHistory getItemRentalHistory(Long itemId) {
        // 1. Buscar o Item
        com.scoutscouts.model.Item item = itemRepository.findById(itemId)
            .orElseThrow(() -> new IllegalArgumentException("Item not found."));

        // 2. Buscar TODOS os alugueres do item (Usando RentalService injetado)
        java.util.List<RentalDtos.RentalSummary> itemRentals = 
            rentalService.getAllRentalsByItem(item.getId()); 

        // 3. Compilar a resposta
        return new ItemRentalsHistory(
            item.getId(),
            item.getName(),
            item.getOwner().getFullName(),
            item.getOwner().getEmail(),
            item.getAvgRating(),
            itemRentals
        );
    }
    
    // --- 3. PLACEHOLDERS PARA DASHBOARDS (Locador/Proprietário) ---

    public RenterDashboard getRenterDashboard(Long renterId) {
        authService.getUserOrThrow(renterId);
        
        // Lógica para filtrar alugueres reais do Renter aqui...
        
        return new RenterDashboard(
            List.of(), // pending
            List.of(), // approved  
            List.of(), // active
            List.of(), // completed
            List.of()  // cancelled
        );
    }

    public OwnerDashboard getOwnerDashboard(Long ownerId) {
        authService.getUserOrThrow(ownerId);
        
        // Lógica para filtrar pedidos de aluguer reais para o Owner aqui...
        
        return new OwnerDashboard(
            List.of(), // pendingRequests
            List.of(), // activeRentals  
            List.of()  // rentalHistory
        );
    }

    // --- 4. DTOs INTERNOS DO DASHBOARD ---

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
}