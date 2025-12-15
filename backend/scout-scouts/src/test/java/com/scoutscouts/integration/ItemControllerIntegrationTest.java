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

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 *
 * KAN-16 Add equipment listing
 * KAN-18 Edit or remove equipment listing
 * KAN-19 Browse equipment catalog
 * KAN-21 View equipment details
 */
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
        itemRepo.deleteAll();
        userRepo.deleteAll();
        categoryRepo.deleteAll();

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

        testCategory = new Category();
        testCategory.setName("Test Category");
        testCategory.setSlug("test-category");
        testCategory = categoryRepo.save(testCategory);

        testItem = new Item();
        testItem.setOwner(testOwner);
        testItem.setName("Test Item");
        testItem.setDescription("Test Description");
        testItem.setPricePerDay(new BigDecimal("15.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);
        testItem.setVisible(true);
        testItem = itemRepo.save(testItem);
    }

    // ---------------------------
    // KAN-16 -> Create listing
    // ---------------------------

    @Test
    void testCreateItem_ValidRequest_Success() throws Exception {
        ItemRequest request = new ItemRequest(
                "New Integration Test Item",
                "Description for integration test",
                "Lisbon",
                "Excellent",
                new BigDecimal("25.00"),
                testCategory.getId(),
                testCategory.getName(),
                ItemStatus.AVAILABLE,
                true,
                List.of("image1.jpg", "image2.jpg"),
                List.of(new AvailabilityPeriod(LocalDate.now().plusDays(1), LocalDate.now().plusDays(10)))
        );

        mockMvc.perform(post("/api/items")
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("New Integration Test Item")))
                .andExpect(jsonPath("$.pricePerDay", is(25.0)))
                .andExpect(jsonPath("$.location", is("Lisbon")));
    }


    // ---------------------------
    // KAN-18 -> Edit listing
    // ---------------------------

    @Test
    void testUpdateItem_OwnerUpdates_Success() throws Exception {
        ItemRequest request = new ItemRequest(
                "Updated Item Name",
                "Updated description",
                "Porto",
                "Good",
                new BigDecimal("20.00"),
                testCategory.getId(),
                testCategory.getName(),
                ItemStatus.AVAILABLE,
                true,
                List.of("new-image.jpg"),
                List.of()
        );

        mockMvc.perform(put("/api/items/{id}", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Updated Item Name")))
                .andExpect(jsonPath("$.pricePerDay", is(20.0)))
                .andExpect(jsonPath("$.location", is("Porto")));
    }

    @Test
    void testUpdateItem_NonOwnerAttempt_Returns500() throws Exception {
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
                .andExpect(status().is5xxServerError())
                .andExpect(jsonPath("$.error").exists());
    }

    // ---------------------------
    // KAN-18 -> Remove listing (soft delete)
    // ---------------------------

    @Test
    void testDeleteItem_SoftDelete_Success() throws Exception {
        mockMvc.perform(delete("/api/items/{id}", testItem.getId())
                        .header("X-User-Id", testOwner.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("INACTIVE")));
    }

    // ---------------------------
    // KAN-18 -> Toggle visibility
    // ---------------------------

    @Test
    void testToggleVisibility_HideItem_Success() throws Exception {
        mockMvc.perform(patch("/api/items/{id}/visibility", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .param("visible", "false"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem("Test Item"))));
    }

    @Test
    void testToggleVisibility_ShowItem_Success() throws Exception {
        testItem.setVisible(false);
        testItem.setStatus(ItemStatus.INACTIVE);
        itemRepo.save(testItem);

        mockMvc.perform(patch("/api/items/{id}/visibility", testItem.getId())
                        .header("X-User-Id", testOwner.getId())
                        .param("visible", "true"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Test Item")));
    }

    // ---------------------------
    // KAN-19 -> Browse catalog
    // ---------------------------

    @Test
    void testListAllVisible_ReturnsOnlyVisibleItems() throws Exception {
        Item hiddenItem = new Item();
        hiddenItem.setOwner(testOwner);
        hiddenItem.setName("Hidden Item");
        hiddenItem.setPricePerDay(new BigDecimal("10.00"));
        hiddenItem.setStatus(ItemStatus.AVAILABLE);
        hiddenItem.setVisible(false);
        itemRepo.save(hiddenItem);

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", not(hasItem("Hidden Item"))))
                .andExpect(jsonPath("$[*].name", hasItem("Test Item")));
    }

    // ---------------------------
    // KAN-21 -> View details
    // ---------------------------

    @Test
    void testGetItemDetails_ReturnsCorrectDetails() throws Exception {
        mockMvc.perform(get("/api/items/{id}", testItem.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(testItem.getId().intValue())))
                .andExpect(jsonPath("$.name", is("Test Item")))
                .andExpect(jsonPath("$.pricePerDay", is(15.0)))
                .andExpect(jsonPath("$.status", is("AVAILABLE")));
    }
}
