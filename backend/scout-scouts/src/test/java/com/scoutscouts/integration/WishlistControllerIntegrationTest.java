package com.scoutscouts.integration;

import com.scoutscouts.service.WishlistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WishlistControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @MockBean private WishlistService wishlistService;

    private final Long renterId = 10L;
    private final Long itemId = 100L;

    
    // EPIC5 -> Wishlist (KAN 125)

    @Test
    void getWishlist_ShouldReturnList_WhenExists() throws Exception {
        when(wishlistService.getWishlistItemIdsByRenter(renterId))
                .thenReturn(List.of("100", "101"));

        mockMvc.perform(get("/api/wishlist/{renterId}", renterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0]", is("100")));
    }

    @Test
    void addItem_ShouldReturn201_WhenSuccess() throws Exception {
        mockMvc.perform(post("/api/wishlist/{renterId}/{itemId}", renterId, itemId))
                .andExpect(status().isCreated());
    }

    @Test
    void addItem_ShouldReturn500_WhenUserOrItemNotFound() throws Exception {
        doThrow(new RuntimeException("Item not found"))
                .when(wishlistService).addItemToWishlist(renterId, itemId);

        mockMvc.perform(post("/api/wishlist/{renterId}/{itemId}", renterId, itemId))
                .andExpect(status().isInternalServerError()); 
    }

    @Test
    void removeItem_ShouldReturn204_WhenSuccess() throws Exception {
        mockMvc.perform(delete("/api/wishlist/{renterId}/{itemId}", renterId, itemId))
                .andExpect(status().isNoContent());
    }
}