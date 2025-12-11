package com.scoutscouts.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class ReviewDtos {

    // Request para criar uma review (mantido)
    public record ReviewRequest(
            @NotNull Long rentalId,
            @NotNull @Min(1) @Max(5) Integer rating,
            @NotBlank String comment
    ) {}

    // Resposta para a lista de reviews (ATUALIZADO)
    public record ReviewSummary(
            Long id,
            Long rentalId,
            String reviewerName,
            int rating,
            String comment,
            Instant createdAt,
            // NOVOS CAMPOS PARA CONTEXTO
            String itemName, 
            Long itemId
    ) {}
}