package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * KAN-17 Set equipment availability and price
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AvailabilityControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Autowired private AppUserRepository userRepo;
    @Autowired private ItemRepository itemRepo;
    @Autowired private ItemAvailabilityRepository availabilityRepo;

    private AppUser testOwner;
    private AppUser testRenter;
    private Item testItem;

    @BeforeEach
    void setUp() {
        availabilityRepo.deleteAll();
        itemRepo.deleteAll();
        userRepo.deleteAll();

        testOwner = new AppUser();
        testOwner.setFullName("Test Owner");
        testOwner.setEmail("owner@test.com");
        testOwner.setPasswordHash("hash");
        testOwner.setRole(UserRole.OWNER);
        testOwner = userRepo.save(testOwner);

        testRenter = new AppUser();
        testRenter.setFullName("Test Renter");
        testRenter.setEmail("renter@test.com");
        testRenter.setPasswordHash("hash");
        testRenter.setRole(UserRole.RENTER);
        testRenter = userRepo.save(testRenter);

        testItem = new Item();
        testItem.setOwner(testOwner);
        testItem.setName("Test Item");
        testItem.setPricePerDay(new BigDecimal("15.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);
        testItem.setVisible(true);
        testItem = itemRepo.save(testItem);
    }

    // ---------------------------
    // KAN-17 -> Price update
    // ---------------------------

    @Test
    void testUpdatePrice_OwnerUpdates_Success() throws Exception {
        mockMvc.perform(put("/api/items/{itemId}/price-availability/price", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pricePerDay\": 20.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pricePerDay", is(20.0)));
    }

    @Test
    void testUpdatePrice_NonOwnerAttempt_Returns500() throws Exception {
        mockMvc.perform(put("/api/items/{itemId}/price-availability/price", testItem.getId())
                        .header("X-User-Id", testRenter.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pricePerDay\": 5.00}"))
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.error").exists());
    }



    // ---------------------------
    // KAN-17 -> Availability periods (new endpoints)
    // ---------------------------

    @Test
    void testSetAvailabilityPeriods_ValidPeriods_Success() throws Exception {
        List<AvailabilityPeriod> periods = List.of(
                new AvailabilityPeriod(LocalDate.now().plusDays(1), LocalDate.now().plusDays(7)),
                new AvailabilityPeriod(LocalDate.now().plusDays(10), LocalDate.now().plusDays(15))
        );

        mockMvc.perform(put("/api/items/{itemId}/price-availability/periods", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(periods)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items/{itemId}/price-availability/periods", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void testSetAvailabilityPeriods_InvalidDates_Returns500_dueToGenericExceptionHandler() throws Exception {
        // Invalid record construction / JSON mapping errors become HttpMessageNotReadableException -> 500 in your handler
        String invalidPeriodsJson = """
            [
              {"startDate":"2030-01-10","endDate":"2030-01-01"}
            ]
            """;

        mockMvc.perform(put("/api/items/{itemId}/price-availability/periods", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPeriodsJson))
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void testAddAvailabilityPeriod_Success() throws Exception {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(5)
        );

        mockMvc.perform(post("/api/items/{itemId}/price-availability/periods", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(period)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items/{itemId}/price-availability/periods", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void testBlockDates_Success() throws Exception {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(3)
        );

        mockMvc.perform(post("/api/items/{itemId}/price-availability/block-dates", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(period)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items/{itemId}/price-availability/check", testItem.getId())
                        .param("startDate", LocalDate.now().plusDays(1).toString())
                        .param("endDate", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)));
    }

    @Test
    void testCheckAvailability_MissingParams_Returns500_dueToGenericExceptionHandler() throws Exception {
        // MissingServletRequestParameterException is caught by your Exception.class handler => 500
        mockMvc.perform(get("/api/items/{itemId}/price-availability/check", testItem.getId())
                        .param("startDate", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    // ---------------------------
    // KAN-17 -> Legacy endpoints still supported
    // ---------------------------

    @Test
    void testOldAvailabilityEndpoints_StillWork() throws Exception {
        AvailabilityPeriod period = new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(3)
        );

        mockMvc.perform(post("/api/items/{itemId}/availability", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(List.of(period))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items/{itemId}/availability", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }
}
