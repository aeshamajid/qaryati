package com.qaryati.verification;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/verification-reviews")
public class VerificationReviewController {

    private final VerificationReviewService reviewService;

    public VerificationReviewController(
            VerificationReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<VerificationReviewResponse> createReview(
            @Valid @RequestBody CreateVerificationReviewRequest request) {

        VerificationReviewResponse response =
                reviewService.createReview(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<List<VerificationReviewResponse>> getAllReviews() {

        return ResponseEntity.ok(reviewService.getAllReviews());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<VerificationReviewResponse> getReviewById(
            @PathVariable Long id) {

        return ResponseEntity.ok(reviewService.getReviewById(id));
    }
}