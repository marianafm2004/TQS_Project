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

    // GET /api/reviews/item/{itemId} - Obtém todas as reviews de um Item
    @GetMapping("/item/{itemId}")
    public ResponseEntity<List<ReviewSummary>> getReviewsByItem(@PathVariable Long itemId) {
        return ResponseEntity.ok(reviewService.getReviewsByItem(itemId));
    }

    // NOVO: GET /api/reviews/user/{userId} - Obtém todas as reviews deixadas pelo Utilizador (para MyReviewsPage)
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ReviewSummary>> getReviewsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.getReviewsByUser(userId));
    }

    // NOVO: GET /api/reviews/item/{itemId}/user/{userId} - Obtém a review de um Utilizador para um Item específico
    @GetMapping("/item/{itemId}/user/{userId}")
    public ResponseEntity<ReviewSummary> getReviewByItemAndUser(
            @PathVariable Long itemId,
            @PathVariable Long userId) {
        // Assume que o Service devolve Optional ou lança exceção se não for encontrado
        return ResponseEntity.ok(reviewService.getReviewByItemAndUser(itemId, userId));
    }
}