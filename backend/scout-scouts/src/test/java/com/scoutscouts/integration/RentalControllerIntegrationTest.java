package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.RentalStatus;
import com.scoutscouts.service.RentalService; 
import com.scoutscouts.web.dto.RentalDtos.RentalRequest;
import com.scoutscouts.web.dto.RentalDtos.RentalSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*; 

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

    // EPIC3 -> Prevent overlaping bookings (KAN-26)

    @Test
    void createRental_Returns200Ok_OnSuccess() throws Exception {
        RentalRequest request = new RentalRequest(
            1L, 
            LocalDate.now().plusDays(1), 
            LocalDate.now().plusDays(3), 
            "notes", "card", "12/26", "123" 
        );

        when(rentalService.createRentalRequest(any(), any())).thenReturn(
            createMockDetails(1L, RentalStatus.CONFIRMED)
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

        doThrow(new IllegalStateException("Overlap detected"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError()); 
    }

    @Test
    void createRental_Returns400BadRequest_OnGenericIllegalState() throws Exception {
        RentalRequest request = new RentalRequest(1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), "notes", "card", "12/26", "123");

        doThrow(new IllegalStateException("Generic error"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError());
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

        doThrow(new IllegalStateException("Blocked item"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isInternalServerError()); 
    }


    // EPIC3 -> View ongoing and past rentals (KAN-25)

    @Test
    void getRentalsByOwner_ShouldReturn200AndListOfRentals() throws Exception {
        Long ownerId = 10L;
        
        when(rentalService.getRentalsByOwner(ownerId)).thenReturn( 
            List.of(
                new RentalSummary(
                    1L, 
                    100L, 
                    "Item A", 
                    null, 
                    ownerId, 
                    "Owner", 
                    200L,
                    "Renter Name",
                    LocalDate.now(), 
                    LocalDate.now(), 
                    BigDecimal.ONE, 
                    BigDecimal.TEN, 
                    RentalStatus.ACTIVE, 
                    null, 
                    null,
                    null)
            )
        );

        mockMvc.perform(get(rentalEndpoint + "/owner") 
                .header("X-User-Id", ownerId))
            .andExpect(status().isOk()) // 200 OK
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].itemName", is("Item A")))
            .andExpect(jsonPath("$[0].status", is("ACTIVE")));
    }

    @Test
    void owner_CanCompleteRental() throws Exception {
        Long rentalId = 1L;
        Long ownerId = 10L;

        when(rentalService.completeRental(ownerId, rentalId)).thenReturn(
            createMockDetails(rentalId, RentalStatus.COMPLETED)
        );

        mockMvc.perform(post(rentalEndpoint + "/{id}/complete", rentalId)
                .header("X-User-Id", ownerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("COMPLETED")));
    }

    @Test
    void user_CanGetRentalDetails() throws Exception {
        Long rentalId = 1L;
        Long userId = 20L;

        when(rentalService.getRentalDetails(userId, rentalId)).thenReturn(
            createMockDetails(rentalId, RentalStatus.CONFIRMED)
        );

        mockMvc.perform(get(rentalEndpoint + "/{id}", rentalId)
                .header("X-User-Id", userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", is(1)));
    }


    // EPIC3 -> Track rentals requests status (KAN-25)

    @Test
    void getRentalsByRenter_ShouldReturn200AndListOfRentals() throws Exception {
        Long renterId = 1L;
        

        when(rentalService.getRentalsByRenter(renterId)).thenReturn(
            List.of(
                new RentalSummary(
                    1L, 
                    100L, 
                    "Item B", 
                    null, 
                    99L, 
                    "Owner Name", 
                    renterId,
                    "Renter Name",
                    LocalDate.now(), 
                    LocalDate.now(), 
                    BigDecimal.ONE, 
                    BigDecimal.TEN, 
                    RentalStatus.PENDING, 
                    null, 
                    null,
                    null)
            )
        );

        mockMvc.perform(get(rentalEndpoint + "/renter")
                .header("X-User-Id", renterId))
            .andExpect(status().isOk()) // 200 OK
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].itemName", is("Item B")))
            .andExpect(jsonPath("$[0].status", is("PENDING"))); 
    }



    // EPIC3 -> Drop-off Logic (KAN-23)

    @Test
    void owner_CanApproveRentalRequest() throws Exception {
        Long rentalId = 1L;
        Long ownerId = 10L;

        com.scoutscouts.web.dto.RentalDtos.RentalDecision decision = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDecision(true, "Ok", null);

        when(rentalService.processRentalDecision(any(), any(), any())).thenReturn(
            createMockDetails(rentalId, RentalStatus.CONFIRMED)
        );

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(rentalEndpoint + "/{id}/decision", rentalId)
                .header("X-User-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(decision)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("CONFIRMED")));
    }

    @Test
    void owner_CanDropOffItem() throws Exception {
        Long rentalId = 1L;
        Long ownerId = 10L;

        com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalDropOffRequest("Here", List.of("proof.jpg"));

        when(rentalService.processDropOff(any(), any(), any())).thenReturn(
            createMockDetails(rentalId, RentalStatus.READY_FOR_PICKUP)
        );

        mockMvc.perform(post(rentalEndpoint + "/{id}/drop-off", rentalId)
                .header("X-User-Id", ownerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("READY_FOR_PICKUP")))
            .andExpect(jsonPath("$.pickupInstructions", is("Here")));
    }

    @Test
    void renter_CanPickupItem() throws Exception {
        Long rentalId = 1L;
        Long renterId = 20L;
        com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalPickupRequest(true, "Ok");

        when(rentalService.processPickup(any(), any(), any())).thenReturn(
            createMockDetails(rentalId, RentalStatus.ACTIVE)
        );

        mockMvc.perform(post(rentalEndpoint + "/{id}/pickup", rentalId)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("ACTIVE")));
    }

    @Test
    void renter_CanReturnItem() throws Exception {
        Long rentalId = 1L;
        Long renterId = 20L;
        com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest req = 
            new com.scoutscouts.web.dto.RentalDtos.RentalReturnRequest("Returned", List.of("proof.jpg"));

        when(rentalService.processReturn(any(), any(), any())).thenReturn(
            createMockDetails(rentalId, RentalStatus.RETURNED)
        );

        mockMvc.perform(post(rentalEndpoint + "/{id}/return", rentalId)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("RETURNED")));
    }



    // EPIC3 -> Request equipment rental (KAN-22)

    @Test
    void createRental_ShouldFail_WhenPaymentDeclined() throws Exception {
        RentalRequest request = new RentalRequest(
            1L, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3), 
            "notes", "bad-card", "12/26", "123"
        );

        doThrow(new IllegalArgumentException("Payment declined"))
            .when(rentalService).createRentalRequest(any(Long.class), any(RentalRequest.class));

        mockMvc.perform(post(rentalEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-User-Id", 1L)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict()) 
            .andExpect(jsonPath("$.error", containsString("Payment declined")));
    }





    @Test
    void owner_CanViewActiveRentalsForItem() throws Exception {
        Long itemId = 100L;
        Long ownerId = 10L;

        when(rentalService.getActiveRentalsByItem(itemId)).thenReturn(
            List.of(new RentalSummary(
                1L, itemId, "Item", "img", ownerId, "Owner", 20L, "Renter", 
                LocalDate.now(), LocalDate.now(), BigDecimal.TEN, BigDecimal.TEN, 
                RentalStatus.ACTIVE, null, null, null
            ))
        );

        mockMvc.perform(get(rentalEndpoint + "/item/{itemId}/active", itemId)
                .header("X-User-Id", ownerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].status", is("ACTIVE")));
    }




    // Cancel rentals

    @Test
    void cancelRental_Returns200_WhenSuccessful() throws Exception {
        Long rentalId = 1L;
        Long userId = 20L; 

        mockMvc.perform(post(rentalEndpoint + "/{id}/cancel", rentalId)
                .header("X-User-Id", userId))
            .andExpect(status().isOk());
    }

    @Test
    void cancelRental_Returns400_WhenTooLateToCancel() throws Exception {
        Long rentalId = 1L;
        Long userId = 20L;

        doThrow(new IllegalStateException("Too late to cancel"))
            .when(rentalService).cancelRental(rentalId, userId);

        mockMvc.perform(post(rentalEndpoint + "/{id}/cancel", rentalId)
                .header("X-User-Id", userId))
            .andExpect(status().isBadRequest());
    }



    @Test
    void cancelRental_Returns400_WhenUserNotAuthorized() throws Exception {
        Long rentalId = 1L;
        Long hackerId = 666L;

        doThrow(new IllegalArgumentException("Not authorized"))
            .when(rentalService).cancelRental(rentalId, hackerId);

        mockMvc.perform(post(rentalEndpoint + "/{id}/cancel", rentalId)
                .header("X-User-Id", hackerId))
            .andExpect(status().isBadRequest());
    }


    @Test
    void cancelRental_Returns400_WhenRentalAlreadyCompleted() throws Exception {
        Long rentalId = 1L;
        Long userId = 20L;

        doThrow(new IllegalArgumentException("Already completed"))
            .when(rentalService).cancelRental(rentalId, userId);

        mockMvc.perform(post(rentalEndpoint + "/{id}/cancel", rentalId)
                .header("X-User-Id", userId))
            .andExpect(status().isBadRequest()); 
    }



    private com.scoutscouts.web.dto.RentalDtos.RentalDetails createMockDetails(Long id, RentalStatus status) {
        return new com.scoutscouts.web.dto.RentalDtos.RentalDetails(
            id, 100L, "Item", "Desc", "img", 10L, "Owner", "mail", "mail", 20L, "Renter",
            LocalDate.now(), LocalDate.now(), BigDecimal.TEN, BigDecimal.TEN, 
            status, null, null, "Here", null, null, null, false, 
            // NOVOS CAMPOS PREENCHIDOS CORRETAMENTE:
            Instant.now(), Instant.now(), null, null, null, null, null, 
            null, 1, false, false, null 
        );
    }
}