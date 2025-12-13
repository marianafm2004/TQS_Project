package com.scoutscouts.unit;

import com.scoutscouts.web.dto.ReviewDtos.ReviewRequest;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewDtoUnitTest {

    private final ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
    private final Validator validator = factory.getValidator();

    // EPIC5 -> Review equipment (KAN-34)
    
    @Test
    void reviewRequest_ShouldPass_WhenValid() {
        ReviewRequest req = new ReviewRequest(1L, 5, "Great item!");
        assertTrue(validator.validate(req).isEmpty());
    }
    
    @Test
    void reviewRequest_ShouldFail_WhenRatingIsTooLow() {
        ReviewRequest req = new ReviewRequest(1L, 0, "Too low rating."); 
        assertFalse(validator.validate(req).isEmpty(), "Rating should be >= 1");
    }

    @Test
    void reviewRequest_ShouldFail_WhenRatingIsTooHigh() {
        ReviewRequest req = new ReviewRequest(1L, 6, "Too high rating."); 
        assertFalse(validator.validate(req).isEmpty(), "Rating should be <= 5");
    }

    @Test
    void reviewRequest_ShouldFail_WhenCommentIsBlank() {
        ReviewRequest req = new ReviewRequest(1L, 5, "   ");
        assertFalse(validator.validate(req).isEmpty(), "Comment should not be blank");
    }


    // EPIC5 -> View renter reviews (KAN-35)

    @Test
    void reviewRequest_ShouldFail_WhenRatingTooLow() {
        ReviewRequest req = new ReviewRequest(1L, 0, "Mau"); 
        assertFalse(validator.validate(req).isEmpty(), "Rating 0 deve falhar");
    }

    @Test
    void reviewRequest_ShouldFail_WhenRatingTooHigh() {
        ReviewRequest req = new ReviewRequest(1L, 6, "Exagerado");
        assertFalse(validator.validate(req).isEmpty(), "Rating 6 deve falhar");
    }

    @Test
    void reviewRequest_ShouldFail_WhenRentalIdIsNull() {
        ReviewRequest req = new ReviewRequest(null, 5, "Ok");
        assertFalse(validator.validate(req).isEmpty(), "RentalId null deve falhar");
    }
}