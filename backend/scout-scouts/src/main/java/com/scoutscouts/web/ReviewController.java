package com.scoutscouts.web;

import com.scoutscouts.service.ReviewService;
import com.scoutscouts.web.dto.ReviewDtos.ReviewRequest;
import com.scoutscouts.web.dto.ReviewDtos.ReviewSummary;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@CrossOrigin(origins = "*")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // POST /api/reviews - Cria uma nova review
    @PostMapping
    public ResponseEntity<ReviewSummary> createReview(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody ReviewRequest request) {
        return ResponseEntity.ok(reviewService.createReview(userId, request));
    }

    // GET /api/reviews/item/{itemId} - Obtém reviews por Item
    @GetMapping("/item/{itemId}")
    public ResponseEntity<List<ReviewSummary>> getReviewsByItem(@PathVariable Long itemId) {
        return ResponseEntity.ok(reviewService.getReviewsByItem(itemId));
    }
}