package com.scoutscouts.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scoutscouts.service.ReviewService;
import com.scoutscouts.web.dto.ReviewDtos.ReviewRequest;
import com.scoutscouts.web.dto.ReviewDtos.ReviewSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private ReviewService reviewService;

    private final Long renterId = 10L;
    private final Long rentalId = 500L;
    
    private final String REVIEW_ENDPOINT = "/api/reviews";
    private final ReviewRequest validRequest = new ReviewRequest(rentalId, 4, "Item was great.");
    private final ReviewSummary successfulSummary = new ReviewSummary(
            1L, 
            rentalId, 
            "Renter Name", 
            4, 
            "Item was great.", 
            Instant.now(), 
            "Tent", 
            100L);


    // EPIC5 -> Review equipment (KAN-34)

    @Test
    void createReview_ShouldReturn200AndSummary_OnSuccess() throws Exception {
        when(reviewService.createReview(anyLong(), any(ReviewRequest.class))) 
                .thenReturn(successfulSummary);

        mockMvc.perform(post(REVIEW_ENDPOINT)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rating", is(4)))
            .andExpect(jsonPath("$.itemName", is("Tent")));
    }

    @Test
    void createReview_ShouldReturn500_WhenRentalStatusIsNotCompleted() throws Exception {
        doThrow(new IllegalStateException("Review can only be submitted after the rental is completed."))
            .when(reviewService).createReview(anyLong(), any(ReviewRequest.class));

        mockMvc.perform(post(REVIEW_ENDPOINT)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest)))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.error", is("Review can only be submitted after the rental is completed.")));
    }

    @Test
    void createReview_ShouldReturn409Conflict_WhenRentalNotFound() throws Exception {
        doThrow(new IllegalArgumentException("Rental not found"))
            .when(reviewService).createReview(anyLong(), any(ReviewRequest.class));

        mockMvc.perform(post(REVIEW_ENDPOINT)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error", is("Rental not found")));
    }

    @Test
    void createReview_ShouldReturn500_WhenReviewAlreadyExists() throws Exception {
        doThrow(new IllegalStateException("A review for this rental already exists."))
            .when(reviewService).createReview(anyLong(), any(ReviewRequest.class));

        mockMvc.perform(post(REVIEW_ENDPOINT)
                .header("X-User-Id", renterId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validRequest)))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.error", is("A review for this rental already exists.")));
    }

    @Test
    void getReviewsByItem_ShouldReturnList() throws Exception {
        Long itemId = 100L; 
        when(reviewService.getReviewsByItem(itemId)).thenReturn(List.of(successfulSummary)); 

        mockMvc.perform(get(REVIEW_ENDPOINT + "/item/{itemId}", (Object) itemId) 
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].comment", is("Item was great.")));
    }
    
    @Test
    void getReviewsByUser_ShouldReturnList() throws Exception {
        Long userId = renterId; 
        when(reviewService.getReviewsByUser(userId)).thenReturn(List.of(successfulSummary)); 

        mockMvc.perform(get(REVIEW_ENDPOINT + "/user/{userId}", (Object) userId)
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].reviewerName", is("Renter Name")));
    }
}