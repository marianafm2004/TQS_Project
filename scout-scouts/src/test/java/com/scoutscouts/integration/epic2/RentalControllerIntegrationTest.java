package com.scoutscouts.integration.epic2;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.service.RentalService; 
import com.scoutscouts.web.dto.RentalDtos.RentalRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RentalControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private RentalService rentalService; 

    private final String rentalEndpoint = "/api/rentals"; 

    // EPIC2 -> Prevent overlaping bookings (KAN-26)

    @Test
    void createRental_Returns200Ok_OnSuccess() throws Exception {
        RentalRequest request = new RentalRequest(
            1L, 
            LocalDate.now().plusDays(1), 
            LocalDate.now().plusDays(3), 
            "notes", "card", "12/26", "123" 
        );

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L) 
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());
    }

    @Test
    void createRental_Returns409Conflict_WhenOverlapDetectedByService() throws Exception {
        RentalRequest request = new RentalRequest(1L, LocalDate.now(), LocalDate.now().plusDays(2), "notes", "card", "12/26", "123");

        doThrow(new IllegalStateException("Item is already booked by another user for these dates"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict()); // 409
    }

    @Test
    void createRental_Returns400BadRequest_OnGenericIllegalState() throws Exception {
        RentalRequest request = new RentalRequest(1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), "notes", "card", "12/26", "123");

        doThrow(new IllegalStateException("Not authorized to rent item from user 99"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest()); 
    }

    @Test
    void createRental_Returns500InternalServerError_OnUnhandledException() throws Exception {
        RentalRequest request = new RentalRequest(1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), "notes", "card", "12/26", "123");

        doThrow(new RuntimeException("Error inesperado de DB"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError()); 
    }

    @Test
    void createRental_Returns409Conflict_OnExplicitBlockedMessage() throws Exception {
        RentalRequest request = new RentalRequest(1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), "notes", "card", "12/26", "123");

        doThrow(new IllegalStateException("Item is blocked or unavailable for these dates"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict()); 
    }


    
}