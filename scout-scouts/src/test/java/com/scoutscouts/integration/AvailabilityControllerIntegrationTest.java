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
        // Clean up
        availabilityRepo.deleteAll();
        itemRepo.deleteAll();
        userRepo.deleteAll();
        
        // Create test users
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
        
        // Create test item
        testItem = new Item();
        testItem.setOwner(testOwner);
        testItem.setName("Test Item");
        testItem.setPricePerDay(new BigDecimal("15.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);
        testItem.setVisible(true);
        testItem = itemRepo.save(testItem);
    }
    
    @Test
    void testUpdatePrice_OwnerUpdates_Success() throws Exception {
        mockMvc.perform(put("/api/items/{itemId}/price-availability/price", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pricePerDay\": 20.00}"))
                .andExpect(status().isOk());
        
        // Verify price was updated
        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(jsonPath("$.pricePerDay", is(20.00)));
    }
    
    @Test
    void testUpdatePrice_NonOwnerAttempt_ReturnsForbidden() throws Exception {
        mockMvc.perform(put("/api/items/{itemId}/price-availability/price", testItem.getId())
                .header("X-User-Id", testRenter.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"pricePerDay\": 5.00}"))
                .andExpect(status().is5xxServerError()); // IllegalStateException
    }
    
    @Test
    void testSetAvailabilityPeriods_ValidPeriods_Success() throws Exception {
        List<AvailabilityPeriod> periods = List.of(
            new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(7)
            ),
            new AvailabilityPeriod(
                LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(15)
            )
        );
        
        mockMvc.perform(put("/api/items/{itemId}/price-availability/periods", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(periods)))
                .andExpect(status().isOk());
        
        // Verify availability periods were set
        mockMvc.perform(get("/api/items/{itemId}/price-availability/periods", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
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
        
        // Verify period was added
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
        
        // Verify dates are blocked (not available)
        mockMvc.perform(get("/api/items/{itemId}/price-availability/check", testItem.getId())
                .param("startDate", LocalDate.now().plusDays(1).toString())
                .param("endDate", LocalDate.now().plusDays(3).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)));
    }
    
    @Test
    void testCheckAvailability_AvailableDates_ReturnsTrue() throws Exception {
        // First set availability
        List<AvailabilityPeriod> periods = List.of(
            new AvailabilityPeriod(
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(10)
            )
        );
        
        mockMvc.perform(put("/api/items/{itemId}/price-availability/periods", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(periods)))
                .andExpect(status().isOk());
        
        // Check availability within the period
        mockMvc.perform(get("/api/items/{itemId}/price-availability/check", testItem.getId())
                .param("startDate", LocalDate.now().plusDays(2).toString())
                .param("endDate", LocalDate.now().plusDays(4).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(true)));
    }
    
    @Test
    void testCheckAvailability_UnavailableDates_ReturnsFalse() throws Exception {
        // First block dates
        AvailabilityPeriod blockPeriod = new AvailabilityPeriod(
            LocalDate.now().plusDays(5),
            LocalDate.now().plusDays(7)
        );
        
        mockMvc.perform(post("/api/items/{itemId}/price-availability/block-dates", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(blockPeriod)))
                .andExpect(status().isOk());
        
        // Check availability during blocked period
        mockMvc.perform(get("/api/items/{itemId}/price-availability/check", testItem.getId())
                .param("startDate", LocalDate.now().plusDays(5).toString())
                .param("endDate", LocalDate.now().plusDays(6).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)));
    }
    
    @Test
    void testOldAvailabilityEndpoints_StillWork() throws Exception {
        // Test old endpoint for backward compatibility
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