package com.scoutscouts.integration;

import com.scoutscouts.model.Category;
import com.scoutscouts.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * EPIC 2 - Equipment Listing and Catalog Browsing (Week 2)
 * Supports KAN-16 (listing needs categories) and KAN-19/20 (catalog filtering by category)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CategoryControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CategoryRepository categoryRepo;

    private Category tents;

    @BeforeEach
    void setUp() {
        categoryRepo.deleteAll();

        tents = new Category();
        tents.setName("Tents");
        tents.setSlug("tents");
        tents = categoryRepo.save(tents);
    }

    @Test
    void listAll_returnsCategories() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Tents")));
    }

    @Test
    void getById_returnsCategory() throws Exception {
        mockMvc.perform(get("/api/categories/{id}", tents.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug", is("tents")));
    }

    @Test
    void getBySlug_returnsCategory() throws Exception {
        mockMvc.perform(get("/api/categories/slug/{slug}", "tents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Tents")));
    }

    @Test
    void createCategory_withoutSlug_autoGeneratesSlug() throws Exception {
        String body = """
            {"name":"Sleeping Bags","slug":null}
            """;

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Sleeping Bags")))
                .andExpect(jsonPath("$.slug", is("sleeping-bags")));
    }
}
