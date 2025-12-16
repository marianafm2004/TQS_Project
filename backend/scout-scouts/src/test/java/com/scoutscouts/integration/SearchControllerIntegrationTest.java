package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * KAN-19 Browse equipment catalog
 * KAN-20 Filter and search equipment
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SearchControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Autowired private AppUserRepository userRepo;
    @Autowired private CategoryRepository categoryRepo;
    @Autowired private ItemRepository itemRepo;
    @Autowired private ItemAvailabilityRepository availabilityRepo;

    private AppUser owner;
    private Category tents;
    private Category backpacks;

    private Item tentLisbon;
    private Item backpackPorto;
    private Item hiddenItem;

    @BeforeEach
    void setUp() {
        availabilityRepo.deleteAll();
        itemRepo.deleteAll();
        userRepo.deleteAll();
        categoryRepo.deleteAll();

        owner = new AppUser();
        owner.setFullName("Owner");
        owner.setEmail("owner@search.test");
        owner.setPasswordHash("hash");
        owner.setRole(UserRole.OWNER);
        owner = userRepo.save(owner);

        tents = new Category();
        tents.setName("Tents");
        tents.setSlug("tents");
        tents = categoryRepo.save(tents);

        backpacks = new Category();
        backpacks.setName("Backpacks");
        backpacks.setSlug("backpacks");
        backpacks = categoryRepo.save(backpacks);

        tentLisbon = new Item();
        tentLisbon.setOwner(owner);
        tentLisbon.setName("Family Tent");
        tentLisbon.setDescription("Big tent for 4 people");
        tentLisbon.setCategory(tents);
        tentLisbon.setLocation("Lisbon");
        tentLisbon.setPricePerDay(new BigDecimal("20.00"));
        tentLisbon.setStatus(ItemStatus.AVAILABLE);
        tentLisbon.setVisible(true);
        tentLisbon = itemRepo.save(tentLisbon);

        backpackPorto = new Item();
        backpackPorto.setOwner(owner);
        backpackPorto.setName("Hiking Backpack");
        backpackPorto.setDescription("40L backpack");
        backpackPorto.setCategory(backpacks);
        backpackPorto.setLocation("Porto");
        backpackPorto.setPricePerDay(new BigDecimal("15.00"));
        backpackPorto.setStatus(ItemStatus.AVAILABLE);
        backpackPorto.setVisible(true);
        backpackPorto = itemRepo.save(backpackPorto);

        hiddenItem = new Item();
        hiddenItem.setOwner(owner);
        hiddenItem.setName("Hidden Stove");
        hiddenItem.setCategory(backpacks);
        hiddenItem.setLocation("Lisbon");
        hiddenItem.setPricePerDay(new BigDecimal("5.00"));
        hiddenItem.setStatus(ItemStatus.AVAILABLE);
        hiddenItem.setVisible(false);
        hiddenItem = itemRepo.save(hiddenItem);
    }

    @Test
    void searchItems_noFilters_returnsOnlyVisibleAvailableItems() throws Exception {
        // KAN-19
        mockMvc.perform(get("/api/search/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[*].name", hasItems("Family Tent", "Hiking Backpack")))
                .andExpect(jsonPath("$.items[*].name", not(hasItem("Hidden Stove"))));
    }

    @Test
    void searchItems_filterByCategoryId_returnsOnlyThatCategory() throws Exception {
        // KAN-20
        mockMvc.perform(get("/api/search/items")
                        .param("categoryId", tents.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name", is("Family Tent")));
    }

    @Test
    void searchItems_filterByLocation_isCaseInsensitiveContains() throws Exception {
        // KAN-20
        mockMvc.perform(get("/api/search/items")
                        .param("location", "lis"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name", is("Family Tent")))
                .andExpect(jsonPath("$.items[0].location", is("Lisbon")));
    }

    @Test
    void searchItems_filterByPriceRange_respectsMinAndMax() throws Exception {
        // KAN-20
        mockMvc.perform(get("/api/search/items")
                        .param("minPrice", "18.00")
                        .param("maxPrice", "30.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].name", is("Family Tent")));
    }

    @Test
    void searchItems_filterByAvailability_excludesItemsWithConflicts() throws Exception {
        // KAN-20
        LocalDate start = LocalDate.now().plusDays(3);
        LocalDate end = LocalDate.now().plusDays(5);

        ItemAvailability blocked = new ItemAvailability(tentLisbon, start, end);
        blocked.setStatus(AvailabilityStatus.BLOCKED);
        availabilityRepo.save(blocked);

        mockMvc.perform(get("/api/search/items")
                        .param("startDate", start.toString())
                        .param("endDate", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].name", hasItem("Hiking Backpack")))
                .andExpect(jsonPath("$.items[*].name", not(hasItem("Family Tent"))));
    }
}
