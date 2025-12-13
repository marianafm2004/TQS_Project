package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.*;
import com.scoutscouts.web.dto.ReviewDtos.ReviewRequest;
import com.scoutscouts.web.dto.ReviewDtos.ReviewSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT) 
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepo;
    @Mock private RentalRepository rentalRepo;
    @Mock private ItemRepository itemRepo;
    @Mock private AuthService authService;
    @Mock private AppUserRepository userRepo;

    @InjectMocks private ReviewService reviewService;

    private AppUser renter;
    private AppUser owner;
    private Item item;
    private Rental completedRental;
    private ReviewRequest validRequest;

    @BeforeEach
    void setUp() {
        renter = new AppUser();
        renter.setId(10L);
        renter.setFullName("Renter Test");
        renter.setRole(UserRole.RENTER);
        renter.setMemberSince(java.time.LocalDate.now());

        owner = new AppUser();
        owner.setId(20L);
        owner.setFullName("Owner Test");
        owner.setRole(UserRole.OWNER);
        owner.setMemberSince(java.time.LocalDate.now());

        item = new Item();
        item.setId(100L);
        item.setName("Tenda");
        item.setOwner(owner);
        item.setAvgRating(BigDecimal.ZERO);
        item.setRatingCount(0);

        completedRental = new Rental();
        completedRental.setId(500L);
        completedRental.setRenter(renter);
        completedRental.setOwner(owner);
        completedRental.setItem(item);
        completedRental.setStatus(RentalStatus.COMPLETED);

        validRequest = new ReviewRequest(500L, 5, "Tudo impecável!");
    }
    
    private void setupSuccessfulMocks() {
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter); 
        when(authService.getUserOrThrow(owner.getId())).thenReturn(owner);   
        when(itemRepo.findById(item.getId())).thenReturn(Optional.of(item)); 
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental)); 
        when(reviewRepo.findByRentalId(anyLong())).thenReturn(Optional.empty());
        when(reviewRepo.save(any(Review.class))).thenAnswer(i -> {
            Review r = i.getArgument(0);
            r.setId(900L);
            r.setRenterId(renter.getId());
            r.setItemId(item.getId());
            r.setOwnerId(owner.getId());
            return r;
        });
        
        when(reviewRepo.findByItemIdOrderByCreatedAtDesc(anyLong())).thenReturn(Collections.emptyList());
        when(itemRepo.findByOwner(owner)).thenReturn(Collections.emptyList());
        when(reviewRepo.findByItemIdIn(anyList())).thenReturn(Collections.emptyList());
    }

    // EPIC5 -> Review equipment (KAN-34)

    @Test
    void createReview_ShouldSucceed_WhenRentalIsCompletedAndValid() {
        setupSuccessfulMocks(); 
        
        when(itemRepo.findByOwner(owner)).thenReturn(List.of(item));
        Review existingReview = new Review(); existingReview.setRating(3);
        when(reviewRepo.findByItemIdOrderByCreatedAtDesc(item.getId())).thenReturn(List.of(existingReview, new Review() {{ setRating(5); }}));
        when(reviewRepo.findByItemIdIn(anyList())).thenReturn(List.of(existingReview, new Review() {{ setRating(5); }}));


        ReviewSummary result = reviewService.createReview(renter.getId(), validRequest);

        assertThat(result.id()).isEqualTo(900L);
        assertThat(result.rating()).isEqualTo(5);
        verify(reviewRepo).save(any(Review.class));
        verify(itemRepo, times(1)).save(any(Item.class)); 
        verify(userRepo).save(any(AppUser.class));
    }
    
    @Test
    void createReview_ShouldThrow_WhenRentalNotFound() {
        when(rentalRepo.findById(500L)).thenReturn(Optional.empty()); 

        Long renterId = renter.getId();

        assertThatThrownBy(() -> reviewService.createReview(renterId, validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rental not found");
        
        verify(reviewRepo, never()).save(any());
    }

    @Test
    void createReview_ShouldThrow_WhenUserIsNotRenter() {
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental)); 
        
        Long unauthorizedUserId = 99L;
        AppUser differentRenter = new AppUser(); 
        differentRenter.setId(unauthorizedUserId);
        completedRental.setRenter(differentRenter); 

        Long renterId = renter.getId();

        assertThatThrownBy(() -> reviewService.createReview(renterId, validRequest)) 
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only the renter can submit a review");
        
        verify(reviewRepo, never()).save(any());
    }

    @Test
    void createReview_ShouldThrow_WhenRentalIsNotCompleted() {
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental));
        
        completedRental.setStatus(RentalStatus.ACTIVE); 
        
        Long renterId = renter.getId();

        assertThatThrownBy(() -> reviewService.createReview(renterId, validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Review can only be submitted after the rental is completed");

        verify(reviewRepo, never()).save(any());
    }

    @Test
    void createReview_ShouldThrow_WhenReviewAlreadyExists() {
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental));
        when(reviewRepo.findByRentalId(500L)).thenReturn(Optional.of(new Review()));

        Long renterId = renter.getId();

        assertThatThrownBy(() -> reviewService.createReview(renterId, validRequest))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("A review for this rental already exists");
        
        verify(reviewRepo, never()).save(any());
    }
    
    @Test
    void updateItemRating_ShouldCalculateAverageCorrectly() {
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental));
        when(reviewRepo.findByRentalId(anyLong())).thenReturn(Optional.empty());
        when(reviewRepo.save(any(Review.class))).thenAnswer(i -> new Review() {{ setId(900L); setRenterId(renter.getId()); setItemId(item.getId()); setOwnerId(owner.getId()); }});

        Review r1 = new Review(); r1.setRating(5);
        Review r2 = new Review(); r2.setRating(3);

        when(reviewRepo.findByItemIdOrderByCreatedAtDesc(item.getId())).thenReturn(List.of(r1, r2));
        when(itemRepo.findByOwner(owner)).thenReturn(List.of(item));
        when(reviewRepo.findByItemIdIn(anyList())).thenReturn(List.of(r1, r2));
        when(authService.getUserOrThrow(anyLong())).thenReturn(renter); 
        when(itemRepo.findById(anyLong())).thenReturn(Optional.of(item));
        
        reviewService.createReview(renter.getId(), validRequest); 
        
        verify(itemRepo).save(argThat(i -> i.getAvgRating().doubleValue() == 4.00));
        verify(itemRepo).save(argThat(i -> i.getRatingCount() == 2));
    }

    @Test
    void updateOwnerRating_ShouldHandleNoItems() {
        when(rentalRepo.findById(completedRental.getId())).thenReturn(Optional.of(completedRental));
        when(reviewRepo.findByRentalId(anyLong())).thenReturn(Optional.empty());
        when(reviewRepo.save(any(Review.class))).thenAnswer(i -> new Review() {{ setId(900L); setRenterId(renter.getId()); setItemId(item.getId()); setOwnerId(owner.getId()); }});
        when(itemRepo.findByOwner(owner)).thenReturn(Collections.emptyList());
        when(authService.getUserOrThrow(anyLong())).thenReturn(renter); 
        when(itemRepo.findById(anyLong())).thenReturn(Optional.of(item));
    
        reviewService.createReview(renter.getId(), validRequest); 
        
        verify(userRepo).save(argThat(user -> user.getAvgRating().doubleValue() == 0.0));
        verify(userRepo).save(argThat(user -> user.getRatingCount() == 0));
    }

    
    // EPIC5 -> View renter reviews (KAN-35)

    @Test
    void getReviewsByItem_ShouldReturnList() {
        Review r = new Review();
        r.setId(1L); r.setRenterId(renter.getId()); r.setItemId(item.getId()); r.setComment("Bom");
        
        when(reviewRepo.findByItemIdOrderByCreatedAtDesc(item.getId())).thenReturn(List.of(r));
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter);
        when(itemRepo.findById(item.getId())).thenReturn(Optional.of(item));

        List<ReviewSummary> result = reviewService.getReviewsByItem(item.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).comment()).isEqualTo("Bom");
    }

    @Test
    void getReviewsByUser_ShouldReturnList() {
        Review r = new Review();
        r.setId(1L); r.setRenterId(renter.getId()); r.setItemId(item.getId());
        
        when(reviewRepo.findByRenterIdOrderByCreatedAtDesc(renter.getId())).thenReturn(List.of(r));
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter);
        when(itemRepo.findById(item.getId())).thenReturn(Optional.of(item));

        List<ReviewSummary> result = reviewService.getReviewsByUser(renter.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).reviewerName()).isEqualTo("Renter Test");
    }

    @Test
    void getReviewByItemAndUser_ShouldReturnReview() {
        Review r = new Review();
        r.setId(1L); r.setRenterId(renter.getId()); r.setItemId(item.getId());
        
        when(reviewRepo.findByItemIdAndRenterId(item.getId(), renter.getId()))
            .thenReturn(Optional.of(r));
        when(authService.getUserOrThrow(renter.getId())).thenReturn(renter);
        when(itemRepo.findById(item.getId())).thenReturn(Optional.of(item));

        ReviewSummary result = reviewService.getReviewByItemAndUser(item.getId(), renter.getId());

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
    }
}