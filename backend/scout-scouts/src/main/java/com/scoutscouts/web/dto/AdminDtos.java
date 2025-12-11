package com.scoutscouts.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class AdminDtos {

    // 1. DTO para Estatísticas Globais
    public record AdminStats(
            long totalUsers,
            long totalOwners,
            long totalItems,
            long totalRentals,
            long completedRentals,
            long activeRentals,
            long disputedRentals,
            BigDecimal avgRatingPlatform,
            BigDecimal totalRevenueSimulated // Simulação da receita da plataforma
    ) {}
    
    // 2. DTO para Resumo de Utilizadores (Lista de gestão)
    public record AdminUserSummary(
            Long id,
            String fullName,
            String email,
            String role,
            boolean active,
            Instant memberSince,
            BigDecimal avgRating
    ) {}
    
    public record ItemRentalsHistory(
        Long itemId,
        String itemName,
        String ownerName,
        String ownerEmail, // Faltava no construtor do erro
        BigDecimal itemAvgRating,
        List<RentalDtos.RentalSummary> rentals
    ) {}
    
    // 3. Request para mudar o estado de ativação
    public record UserDeactivationRequest(
            boolean setActive // true para ativar, false para desativar
    ) {}
}