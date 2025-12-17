package com.scoutscouts.integration;

import com.scoutscouts.model.RentalStatus;
import com.scoutscouts.service.RentalService;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OwnerTransactionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RentalService rentalService;


    // EPIC4 -> Transaction history for owners (KNA-31)

    @Test
    void owner_ShouldSeeCompletedRentals_AsTransactionHistory() throws Exception {
        Long ownerId = 50L;

        RentalSummary completedRental = new RentalSummary(
            101L, 
            200L, "Tenda Deluxe", "img.jpg", 
            ownerId, "Owner Name", 
            300L, "Renter Name",
            LocalDate.now().minusDays(5), 
            LocalDate.now().minusDays(2), 
            BigDecimal.valueOf(20.00), 
            BigDecimal.valueOf(60.00), 
            RentalStatus.COMPLETED,    
            null, null, null
        );

        when(rentalService.getRentalsByOwner(ownerId)).thenReturn(List.of(completedRental));

        mockMvc.perform(get("/api/rentals/owner")
                .header("X-User-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].totalPrice", is(60.0)))
            .andExpect(jsonPath("$[0].status", is("COMPLETED")))
            .andExpect(jsonPath("$[0].itemName", is("Tenda Deluxe")));
    }

    @Test
    void owner_ShouldSeeEmptyHistory_WhenNoRentalsExist() throws Exception {
        Long ownerId = 50L;

        when(rentalService.getRentalsByOwner(ownerId)).thenReturn(List.of());

        mockMvc.perform(get("/api/rentals/owner")
                .header("X-User-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk()) 
            .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(0))); 
    }
}