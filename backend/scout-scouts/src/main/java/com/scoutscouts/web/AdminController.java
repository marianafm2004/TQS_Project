package com.scoutscouts.web;

import com.scoutscouts.service.AdminService;
import com.scoutscouts.service.AdminService.*; // Importar os DTOs do Service
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestHeader("X-User-Id") Long adminId,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        
        return ResponseEntity.ok(adminService.getAllUsers(adminId, role, search, page, size));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<UserResponse> getUser(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId) {
        
        return ResponseEntity.ok(adminService.getUser(adminId, userId));
    }

    @PutMapping("/users/{userId}")
    public ResponseEntity<UserResponse> updateUser(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long userId,
            @RequestBody AdminUpdateUserRequest request) {
        
        return ResponseEntity.ok(adminService.updateUser(adminId, userId, request));
    }

    @GetMapping("/stats")
    public ResponseEntity<PlatformStats> getPlatformStats(
            @RequestHeader("X-User-Id") Long adminId) {
        
        return ResponseEntity.ok(adminService.getPlatformStats(adminId));
    }
}