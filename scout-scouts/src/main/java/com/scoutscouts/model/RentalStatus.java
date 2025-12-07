package com.scoutscouts.model;

public enum RentalStatus {
    PENDING,            // À espera de aprovação
    CONFIRMED,          // Aprovado e pago, aguarda entrega
    
    // --- NOVOS ESTADOS ---
    READY_FOR_PICKUP,   // Owner deixou o item no local (com foto)
    ACTIVE,             // Renter levantou e confirmou estado
    RETURNED,           // Renter devolveu no local (com foto)
    // ---------------------
    
    COMPLETED,          // Finalizado com sucesso
    CANCELLED,          // Cancelado antes de começar
    DISPUTED            // Problema reportado
}