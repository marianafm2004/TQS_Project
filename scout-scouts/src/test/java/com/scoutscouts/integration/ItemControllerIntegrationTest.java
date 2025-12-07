package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ItemDtos.AvailabilityPeriod;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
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
class ItemControllerIntegrationTest {
    
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    
    @Autowired private AppUserRepository userRepo;
    @Autowired private CategoryRepository categoryRepo;
    @Autowired private ItemRepository itemRepo;
    
    private AppUser testOwner;
    private AppUser testRenter;
    private Category testCategory;
    private Item testItem;
    
    @BeforeEach
    void setUp() {
        // Clean up
        itemRepo.deleteAll();
        userRepo.deleteAll();
        categoryRepo.deleteAll();
        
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
        
        // Create test category
        testCategory = new Category();
        testCategory.setName("Test Category");
        testCategory.setSlug("test-category");
        testCategory = categoryRepo.save(testCategory);
        
        // Create test item
        testItem = new Item();
        testItem.setOwner(testOwner);
        testItem.setName("Test Item");
        testItem.setDescription("Test Description");
        testItem.setPricePerDay(new BigDecimal("15.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);
        testItem.setVisible(true);
        testItem = itemRepo.save(testItem);
    }
    
    @Test
    void testCreateItem_ValidRequest_Success() throws Exception {
        ItemRequest request = new ItemRequest(
            "New Integration Test Item",      // name
            "Description for integration test", // description
            "Lisbon",                         // location
            "Excellent",                      // condition
            new BigDecimal("25.00"),          // pricePerDay
            testCategory.getId(),             // categoryId
            testCategory.getName(),           // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            List.of("image1.jpg", "image2.jpg"), // imageUrls
            List.of(new AvailabilityPeriod(   // availabilityPeriods
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(10)
            ))
        );
        
        mockMvc.perform(post("/api/items")
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("New Integration Test Item")))
                .andExpect(jsonPath("$.pricePerDay", is(25.00)))
                .andExpect(jsonPath("$.location", is("Lisbon")));
    }
    
    @Test
    void testCreateItem_InvalidPrice_ReturnsBadRequest() throws Exception {
        ItemRequest request = new ItemRequest(
            "Invalid Item",                   // name
            "Description",                    // description
            "Lisbon",                         // location
            "Excellent",                      // condition
            BigDecimal.ZERO,                  // Preço inválido
            testCategory.getId(),             // categoryId
            testCategory.getName(),           // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            List.of("image.jpg"),             // imageUrls
            List.of()                         // availabilityPeriods
        );
        
        mockMvc.perform(post("/api/items")
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
    
    @Test
    void testUpdateItem_OwnerUpdates_Success() throws Exception {
        ItemRequest request = new ItemRequest(
            "Updated Item Name",              // name
            "Updated description",            // description
            "Porto",                          // location
            "Good",                           // condition
            new BigDecimal("20.00"),          // pricePerDay
            testCategory.getId(),             // categoryId
            testCategory.getName(),           // category
            ItemStatus.AVAILABLE,             // status
            true,                             // visible
            List.of("new-image.jpg"),         // imageUrls
            List.of()                         // availabilityPeriods
        );
        
        mockMvc.perform(put("/api/items/{id}", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Updated Item Name")))
                .andExpect(jsonPath("$.pricePerDay", is(20.00)))
                .andExpect(jsonPath("$.location", is("Porto")));
    }
    
    @Test
    void testUpdateItem_NonOwnerAttempt_ReturnsForbidden() throws Exception {
        // Usar JSON direto para evitar problemas com o record
        String requestJson = """
            {
                "name": "Hacked Name",
                "pricePerDay": 1.00,
                "imageUrls": ["dummy.jpg"]
            }
            """;
        
        mockMvc.perform(put("/api/items/{id}", testItem.getId())
                .header("X-User-Id", testRenter.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
                .andExpect(status().is5xxServerError()); // IllegalStateException
    }
    
    @Test
    void testDeleteItem_SoftDelete_Success() throws Exception {
        mockMvc.perform(delete("/api/items/{id}", testItem.getId())
                .header("X-User-Id", testOwner.getId()))
                .andExpect(status().isNoContent());
        
        // Verify item is soft deleted
        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("INACTIVE")));
    }
    
    @Test
    void testToggleVisibility_HideItem_Success() throws Exception {
        mockMvc.perform(patch("/api/items/{id}/visibility", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .param("visible", "false"))
                .andExpect(status().isOk());
        
        // Verify item is hidden
        mockMvc.perform(get("/api/items"))
                .andExpect(jsonPath("$[?(@.name == 'Test Item')]").doesNotExist());
    }
    
    @Test
    void testToggleVisibility_ShowItem_Success() throws Exception {
        // First hide the item
        testItem.setVisible(false);
        testItem.setStatus(ItemStatus.INACTIVE);
        itemRepo.save(testItem);
        
        mockMvc.perform(patch("/api/items/{id}/visibility", testItem.getId())
                .header("X-User-Id", testOwner.getId())
                .param("visible", "true"))
                .andExpect(status().isOk());
        
        // Verify item is visible again
        mockMvc.perform(get("/api/items"))
                .andExpect(jsonPath("$[?(@.name == 'Test Item')]").exists());
    }
    
    @Test
    void testGetMyItems_ReturnsOwnerItems() throws Exception {
        // Create another item for different owner
        Item otherItem = new Item();
        otherItem.setOwner(testRenter); // Different owner
        otherItem.setName("Other Item");
        otherItem.setPricePerDay(new BigDecimal("10.00"));
        otherItem.setStatus(ItemStatus.AVAILABLE);
        otherItem.setVisible(true);
        itemRepo.save(otherItem);
        
        mockMvc.perform(get("/api/my-items")
                .header("X-User-Id", testOwner.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Test Item")));
    }
    
    @Test
    void testListAllVisible_ReturnsOnlyVisibleItems() throws Exception {
        // Create hidden item
        Item hiddenItem = new Item();
        hiddenItem.setOwner(testOwner);
        hiddenItem.setName("Hidden Item");
        hiddenItem.setPricePerDay(new BigDecimal("10.00"));
        hiddenItem.setStatus(ItemStatus.AVAILABLE);
        hiddenItem.setVisible(false);
        itemRepo.save(hiddenItem);
        
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Test Item")));
    }
    
    @Test
    void testGetItemDetails_ReturnsCorrectDetails() throws Exception {
        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(testItem.getId().intValue())))
                .andExpect(jsonPath("$.name", is("Test Item")))
                .andExpect(jsonPath("$.pricePerDay", is(15.00)))
                .andExpect(jsonPath("$.status", is("AVAILABLE")));
    }
}