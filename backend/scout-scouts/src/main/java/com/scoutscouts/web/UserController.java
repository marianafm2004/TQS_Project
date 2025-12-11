package com.scoutscouts.web;

import com.scoutscouts.service.UserService;
import com.scoutscouts.web.dto.UserDtos.UpdateProfileRequest;
import com.scoutscouts.web.dto.UserDtos.UserProfileResponse;
import com.scoutscouts.web.dto.UserDtos.ChangePasswordRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Get my profile
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(userService.getProfile(userId));
    }

    // Get user by ID (for compatibility with frontend)
    @GetMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> getUserById(
            @PathVariable Long userId) {
        return ResponseEntity.ok(userService.getProfile(userId));
    }

    // Get public profile of any user
    @GetMapping("/{userId}/profile")
    public ResponseEntity<UserProfileResponse> getUserProfile(
            @PathVariable Long userId) {
        return ResponseEntity.ok(userService.getUserPublicProfile(userId));
    }

    // Update my profile
    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    // Update user by ID (for compatibility with frontend)
    @PutMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> updateUserById(
            @PathVariable Long userId,
            @RequestHeader("X-User-Id") Long requestUserId,
            @RequestBody UpdateProfileRequest request) {
        // Verificar se o usuário está atualizando seu próprio perfil
        if (!userId.equals(requestUserId)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    // Change password
    @PatchMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userId, request);
        return ResponseEntity.ok().build();
    }

    // Update specific fields (PATCH)
    @PatchMapping("/me")
    public ResponseEntity<UserProfileResponse> partialUpdateProfile(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }
}