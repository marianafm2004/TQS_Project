package com.scoutscouts.web.dto;

import java.time.LocalDate;

public class UserDtos {

    // DTO para atualizar perfil
    public record UpdateProfileRequest(
            String fullName,
            String phone,
            String location,
            String bio,
            Boolean notificationsEnabled,
            Boolean privateProfile
    ) {}

    // DTO para resposta do perfil
    public record UserProfileResponse(
            Long id,
            String fullName,
            String email,
            String role,
            String phone,
            String location,
            String bio,
            LocalDate memberSince,
            boolean verifiedOwner,
            boolean notificationsEnabled,
            boolean privateProfile,
            double avgRating,
            int ratingCount
    ) {}

    // DTO para mudar password
    public record ChangePasswordRequest(
            String currentPassword,
            String newPassword
    ) {}
}