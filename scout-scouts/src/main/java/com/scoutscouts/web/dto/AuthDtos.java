package com.scoutscouts.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class AuthDtos {

    // Register request from frontend - with validation
    public record RegisterRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
            @NotBlank(message = "Password is required") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            String role,      // "RENTER" or "OWNER" or "ADMIN"
            String adminCode  // optional, only used if role=ADMIN
    ) {}

    // Login request from frontend - with validation
    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    // User data returned to frontend (ATUALIZADO)
    public record AuthUser(
            Long id,
            String fullName,
            String email,
            String role,
            boolean verifiedOwner,
            // NOVOS CAMPOS DO RATING
            BigDecimal avgRating,
            int ratingCount
    ) {}

    // Simple response (no JWT yet)
    public record AuthResponse(
            AuthUser user
    ) {}
}