package com.scoutscouts.web;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AppUserRepository userRepo;
    private final AuthService authService;

    public AdminController(AppUserRepository userRepo, AuthService authService) {
        this.userRepo = userRepo;
        this.authService = authService;
    }

    // Middleware para verificar admin
    private AppUser verifyAdmin(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        if (user.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Admin access required");
        }
        return user;
    }

    // List all users with optional filters
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestHeader("X-User-Id") Long adminId,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        
        verifyAdmin(adminId);
        
        List<AppUser> allUsers = userRepo.findAll();
        
        // Apply filters
        List<AppUser> filtered = allUsers.stream()
                .filter(user -> role == null || user.getRole().name().equalsIgnoreCase(role))
                .filter(user -> search == null || 
                        user.getFullName().toLowerCase().contains(search.toLowerCase()) ||
                        user.getEmail().toLowerCase().contains(search.toLowerCase()))
                .skip((long)page * size)
                .limit(size)
                .collect(Collectors.toList());
        
        List<UserResponse> response = filtered.stream()
                .map(this::toUserResponse)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(response);
    }

    // Get user by ID
    @GetMapping("/users/{userId}")
    public ResponseEntity<UserResponse> getUser(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId) {
        
        verifyAdmin(adminId);
        
        AppUser user = authService.getUserOrThrow(userId);
        return ResponseEntity.ok(toUserResponse(user));
    }

    @PutMapping("/users/{userId}")
    public ResponseEntity<UserResponse> updateUser(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId,
            @RequestBody AdminUpdateUserRequest request) {
        
        verifyAdmin(adminId);
        
        AppUser user = authService.getUserOrThrow(userId);
        
        // NÃO PERMITIR mudar role - IGNORAR se vier no request
        // if (request.role() != null) {
        //     user.setRole(UserRole.valueOf(request.role().toUpperCase()));
        // }
        
        // NÃO PERMITIR mudar verifiedOwner - IGNORAR se vier no request  
        // if (request.verifiedOwner() != null) {
        //     user.setVerifiedOwner(request.verifiedOwner());
        // }
        
        // ÚNICA OPERAÇÃO PERMITIDA: desativar usuário (active: false)
        if (request.active() != null) {
            // Se tentar definir como true (reativar) mas o usuário já está desativado
            if (request.active() && !user.isActive()) {
                throw new IllegalArgumentException("Cannot reactivate user. Users can only be deactivated.");
            }
            // Se tentar definir como false (desativar) - PERMITIDO
            if (!request.active()) {
                user.setActive(false);
            }
            // Se tentar definir como true e já está ativo, não faz nada
        }
        
        userRepo.save(user);
        return ResponseEntity.ok(toUserResponse(user));
    }

    // Platform statistics
    @GetMapping("/stats")
    public ResponseEntity<PlatformStats> getPlatformStats(
            @RequestHeader("X-User-Id") Long adminId) {
        
        verifyAdmin(adminId);
        
        long totalUsers = userRepo.count();
        long owners = userRepo.findAll().stream()
                .filter(u -> u.getRole() == UserRole.OWNER)
                .count();
        long renters = userRepo.findAll().stream()
                .filter(u -> u.getRole() == UserRole.RENTER)
                .count();
        
        // You would also count items, rentals, etc.
        
        return ResponseEntity.ok(new PlatformStats(
                totalUsers, owners, renters, 0, 0, 0 // placeholder counts
        ));
    }

    // DTOs
    private UserResponse toUserResponse(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole().name(),
                user.getPhone(),
                user.getLocation(),
                user.getMemberSince(),
                user.isVerifiedOwner(),
                user.isActive(),
                user.getCreatedAt()
        );
    }

    public record AdminUpdateUserRequest(
            String role,
            Boolean verifiedOwner,
            Boolean active 
    ) {}

    public record UserResponse(
        Long id,
        String fullName,
        String email,
        String role,
        String phone,
        String location,
        java.time.LocalDate memberSince,
        boolean verifiedOwner,
        boolean active,  
        java.time.Instant createdAt
    ) {}

    public record PlatformStats(
            long totalUsers,
            long totalOwners,
            long totalRenters,
            long totalItems,
            long totalRentals,
            long activeRentals
    ) {}
}