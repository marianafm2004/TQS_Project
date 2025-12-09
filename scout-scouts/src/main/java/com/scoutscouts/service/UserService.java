package com.scoutscouts.service;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.repository.AppUserRepository;
import com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;
import com.scoutscouts.web.dto.UserDtos.ChangePasswordRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final AppUserRepository userRepo;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository userRepo, 
                      AuthService authService,
                      PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
    }

    public UserProfileResponse getProfile(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        return toProfileResponse(user);
    }

    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        AppUser user = authService.getUserOrThrow(userId);

        // Update fields if provided
        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName());
        }
        if (request.phone() != null && !request.phone().isBlank()) {
            user.setPhone(request.phone());
        }
        if (request.location() != null && !request.location().isBlank()) {
            user.setLocation(request.location());
        }
        if (request.bio() != null) {
            user.setBio(request.bio());
        }
        if (request.notificationsEnabled() != null) {
            user.setNotificationsEnabled(request.notificationsEnabled());
        }
        if (request.privateProfile() != null) {
            user.setPrivateProfile(request.privateProfile());
        }

        userRepo.save(user);
        return toProfileResponse(user);
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        AppUser user = authService.getUserOrThrow(userId);

        // Verify current password
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        // Validate new password
        if (request.newPassword() == null || request.newPassword().length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters");
        }

        // Update password
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepo.save(user);
    }

    public UserProfileResponse getUserProfile(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        return toProfileResponse(user);
    }

    public UserProfileResponse getUserPublicProfile(Long userId) {
        AppUser user = authService.getUserOrThrow(userId);
        
        // For public profile, hide private info if user has private profile
        if (user.isPrivateProfile()) {
            return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                null, // Hide email
                user.getRole().name(),
                null, // Hide phone
                user.getLocation(), // Keep location
                null, // Hide bio
                user.getMemberSince(),
                user.isVerifiedOwner(),
                false, // Don't show notification settings
                true, // It's private
                user.getAvgRating() != null ? user.getAvgRating().doubleValue() : 0.0,
                user.getRatingCount()
            );
        }
        
        return toProfileResponse(user);
    }

    private UserProfileResponse toProfileResponse(AppUser user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name(),
            user.getPhone(),
            user.getLocation(),
            user.getBio(),
            user.getMemberSince(),
            user.isVerifiedOwner(),
            user.isNotificationsEnabled(),
            user.isPrivateProfile(),
            user.getAvgRating() != null ? user.getAvgRating().doubleValue() : 0.0,
            user.getRatingCount()
        );
    }
}