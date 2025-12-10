package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.UserRole;
import com.scoutscouts.repository.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminService {

    private final AppUserRepository userRepo;
    private final AuthService authService;

    public AdminService(AppUserRepository userRepo, AuthService authService) {
        this.userRepo = userRepo;
        this.authService = authService;
    }

    // Security
    private void verifyAdmin(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        if (user.getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Admin access required");
        }
    }

    // Listing and filtering
    public List<UserResponse> getAllUsers(Long adminId, String role, String search, int page, int size) {
        verifyAdmin(adminId);

        List<AppUser> allUsers = userRepo.findAll();

        return allUsers.stream()
                .filter(user -> role == null || user.getRole().name().equalsIgnoreCase(role))
                .filter(user -> search == null ||
                        user.getFullName().toLowerCase().contains(search.toLowerCase()) ||
                        user.getEmail().toLowerCase().contains(search.toLowerCase()))
                .skip((long) page * size)
                .limit(size)
                .map(this::toUserResponse)
                .collect(Collectors.toList());
    }

    // Obtain a single user
    public UserResponse getUser(Long adminId, Long userId) {
        verifyAdmin(adminId);
        AppUser user = authService.getUserOrThrow(userId);
        return toUserResponse(user);
    }

    // Update user (deactivate)
    public UserResponse updateUser(Long adminId, Long userId, AdminUpdateUserRequest request) {
        verifyAdmin(adminId);
        AppUser user = authService.getUserOrThrow(userId);

        if (request.active() != null) {
            if (request.active() && !user.isActive()) {
                throw new IllegalArgumentException("Cannot reactivate user. Users can only be deactivated.");
            }
            if (!request.active()) {
                user.setActive(false);
            }
        }

        userRepo.save(user);
        return toUserResponse(user);
    }

    // Statistics
    public PlatformStats getPlatformStats(Long adminId) {
        verifyAdmin(adminId);

        long totalUsers = userRepo.count();
        long owners = userRepo.findAll().stream().filter(u -> u.getRole() == UserRole.OWNER).count();
        long renters = userRepo.findAll().stream().filter(u -> u.getRole() == UserRole.RENTER).count();

        return new PlatformStats(totalUsers, owners, renters, 0, 0, 0);
    }

    // Mapping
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

    // --- DTOs (Records) ---
    public record AdminUpdateUserRequest(String role, Boolean verifiedOwner, Boolean active) {}

    public record UserResponse(
            Long id, String fullName, String email, String role, String phone,
            String location, java.time.LocalDate memberSince, boolean verifiedOwner,
            boolean active, java.time.Instant createdAt
    ) {}

    public record PlatformStats(
            long totalUsers, long totalOwners, long totalRenters,
            long totalItems, long totalRentals, long activeRentals
    ) {}
}