package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ReviewDtos.ReviewRequest;
import com.scoutscouts.web.dto.ReviewDtos.ReviewSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepo;
    private final RentalRepository rentalRepo;
    private final ItemRepository itemRepo;
    private final AuthService authService;
    private final AppUserRepository userRepo; // NOVO: Para atualizar o Owner

    public ReviewService(ReviewRepository reviewRepo, 
                         RentalRepository rentalRepo, 
                         ItemRepository itemRepo, 
                         AuthService authService,
                         AppUserRepository userRepo) { // Injeção do AppUserRepository
        this.reviewRepo = reviewRepo;
        this.rentalRepo = rentalRepo;
        this.itemRepo = itemRepo;
        this.authService = authService;
        this.userRepo = userRepo;
    }

    public ReviewSummary createReview(Long userId, ReviewRequest req) {
        Rental rental = rentalRepo.findById(req.rentalId())
                .orElseThrow(() -> new IllegalArgumentException("Rental not found"));

        if (!rental.getRenter().getId().equals(userId)) {
            throw new IllegalStateException("Only the renter can submit a review for this rental.");
        }

        if (rental.getStatus() != RentalStatus.COMPLETED) {
            throw new IllegalStateException("Review can only be submitted after the rental is completed.");
        }

        if (reviewRepo.findByRentalId(req.rentalId()).isPresent()) {
            throw new IllegalStateException("A review for this rental already exists.");
        }
        
        Review review = new Review();
        review.setRentalId(rental.getId());
        review.setItemId(rental.getItem().getId());
        review.setOwnerId(rental.getOwner().getId());
        review.setRenterId(rental.getRenter().getId());
        review.setRating(req.rating());
        review.setComment(req.comment());
        
        reviewRepo.save(review);
        
        // 1. Atualizar Média do Item
        updateItemRating(rental.getItem());
        
        // 2. NOVO: Atualizar Média do Owner
        updateOwnerRating(rental.getOwner());

        return toSummary(review);
    }

    // Método que calcula e atualiza a média do ITEM
    private void updateItemRating(Item item) {
        List<Review> reviews = reviewRepo.findByItemIdOrderByCreatedAtDesc(item.getId());
        
        if (reviews.isEmpty()) {
            item.setAvgRating(BigDecimal.ZERO);
            item.setRatingCount(0);
        } else {
            double totalRating = reviews.stream().mapToInt(Review::getRating).sum();
            int count = reviews.size();
            
            BigDecimal newAvg = BigDecimal.valueOf(totalRating / count)
                                         .setScale(2, RoundingMode.HALF_UP);

            item.setAvgRating(newAvg);
            item.setRatingCount(count);
        }
        
        itemRepo.save(item);
    }
    
    // NOVO MÉTODO: Calcula e atualiza a média do OWNER (Agrega todas as reviews dos seus itens)
    private void updateOwnerRating(AppUser owner) {
        // Encontrar todos os itens deste Owner
        List<Item> items = itemRepo.findByOwner(owner);

        if (items.isEmpty()) {
            owner.setAvgRating(BigDecimal.ZERO);
            owner.setRatingCount(0);
            userRepo.save(owner);
            return;
        }

        List<Long> itemIds = items.stream().map(Item::getId).collect(Collectors.toList());

        // Encontrar todas as reviews de TODOS os itens deste Owner
        List<Review> allOwnerReviews = reviewRepo.findByItemIdIn(itemIds);

        if (allOwnerReviews.isEmpty()) {
            owner.setAvgRating(BigDecimal.ZERO);
            owner.setRatingCount(0);
        } else {
            double totalRating = allOwnerReviews.stream().mapToInt(Review::getRating).sum();
            int count = allOwnerReviews.size();

            BigDecimal newAvg = BigDecimal.valueOf(totalRating / count)
                                         .setScale(2, RoundingMode.HALF_UP);

            owner.setAvgRating(newAvg);
            owner.setRatingCount(count);
        }

        userRepo.save(owner); // Salva o utilizador com o rating atualizado
    }

    public List<ReviewSummary> getReviewsByItem(Long itemId) {
        return reviewRepo.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    private ReviewSummary toSummary(Review r) {
        AppUser reviewer = authService.getUserOrThrow(r.getRenterId());
        
        return new ReviewSummary(
            r.getId(),
            r.getRentalId(),
            reviewer.getFullName(),
            r.getRating(),
            r.getComment(),
            r.getCreatedAt()
        );
    }
}