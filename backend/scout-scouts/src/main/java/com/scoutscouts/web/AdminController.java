package com.scoutscouts.web;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
import com.scoutscouts.service.DashboardService;
import com.scoutscouts.service.ItemService;
import com.scoutscouts.service.RentalService;
import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.AdminDtos.AdminStats;
import com.scoutscouts.web.dto.AdminDtos.AdminUserSummary;
import com.scoutscouts.web.dto.AdminDtos.UserDeactivationRequest;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;
import com.scoutscouts.web.dto.AdminDtos.ItemRentalsHistory; // ESTE É O CORRETO!
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AppUserRepository userRepo;
    private final AuthService authService;
    private final DashboardService dashboardService;
    private final UserService userService;
    private final ItemService itemService;
    private final RentalService rentalService;

    public AdminController(AppUserRepository userRepo, AuthService authService,
                           DashboardService dashboardService, UserService userService,
                           ItemService itemService, RentalService rentalService) { 
        this.userRepo = userRepo;
        this.authService = authService;
        this.dashboardService = dashboardService;
        this.userService = userService;
        this.itemService = itemService;
        this.rentalService = rentalService;
    }

    private AppUser verifyAdmin(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        if (user.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Admin access required");
        }
        return user;
    }

    // --- 📊 ESTATÍSTICAS ---
    @GetMapping("/stats")
    public ResponseEntity<AdminStats> getPlatformStats(@RequestHeader("X-User-Id") Long adminId) {
        return ResponseEntity.ok(dashboardService.getAdminStats(adminId));
    }

    // --- 👤 GESTÃO DE UTILIZADORES ---
    @GetMapping("/users")
    public ResponseEntity<List<AdminUserSummary>> getAllUsersList(@RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(userService.getAllUsers(userId));
    }

    @PostMapping("/users/{targetUserId}/status")
    public ResponseEntity<AdminUserSummary> setUserStatus(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long targetUserId,
            @RequestBody UserDeactivationRequest request) {
        return ResponseEntity.ok(userService.setUserActiveStatus(userId, targetUserId, request.setActive()));
    }

    // --- 🕵️‍♂️ DETALHES ESPECÍFICOS (PERFIL E HISTÓRICO) ---

    // 1. Ver Detalhes do User (Genérico)
    @GetMapping("/users/{userId}")
    public ResponseEntity<UserResponse> getUser(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId) {
        verifyAdmin(adminId);
        AppUser user = authService.getUserOrThrow(userId);
        return ResponseEntity.ok(toUserResponse(user));
    }

    // 2. Ver Histórico de Alugueres do RENTER
    @GetMapping("/users/{userId}/rentals")
    public ResponseEntity<List<RentalSummary>> getUserRentals(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId) {
        verifyAdmin(adminId);
        return ResponseEntity.ok(rentalService.getRentalsByRenter(userId));
    }

    // 3. Ver Inventário do OWNER
    @GetMapping("/users/{userId}/inventory")
    public ResponseEntity<List<ItemSummary>> getUserInventory(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId) {
        verifyAdmin(adminId);
        return ResponseEntity.ok(itemService.listByOwner(userId));
    }
    
    // 4. NOVO: Histórico de Aluguer por Item (USADO NA ADMIN FRONTEND)
    @GetMapping("/items/{itemId}/rentals")
    public ResponseEntity<ItemRentalsHistory> getItemRentalHistory(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long itemId) {
        
        verifyAdmin(adminId);
        // O tipo de retorno agora corresponde ao que o DashboardService devolve
        return ResponseEntity.ok(dashboardService.getItemRentalHistory(itemId));
    }


    // --- 📦 GESTÃO GERAL ---
    @GetMapping("/items")
    public ResponseEntity<List<ItemSummary>> getAllItems(@RequestHeader("X-User-Id") Long adminId) {
        return ResponseEntity.ok(itemService.getAllItemsForAdmin(adminId));
    }
    
    // --- DTOs (Internos/Locais) ---
    
    private UserResponse toUserResponse(AppUser user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getRole().name(),
                user.getPhone(), user.getLocation(), user.getMemberSince(),
                user.isVerifiedOwner(), user.isActive(), user.getCreatedAt(),
                user.getAvgRating()
        );
    }

    public record UserResponse(
        Long id, String fullName, String email, String role, String phone,
        String location, java.time.LocalDate memberSince, boolean verifiedOwner,
        boolean active, java.time.Instant createdAt, java.math.BigDecimal avgRating
    ) {}
}