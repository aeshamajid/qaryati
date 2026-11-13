
package com.qaryati.verification;

import com.qaryati.audit.AuditLogService;
import com.qaryati.user.User;
import com.qaryati.user.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VerificationReviewService {

    private final VerificationReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;
    private final AuditLogService auditLogService;

    public VerificationReviewService(
            VerificationReviewRepository reviewRepository,
            UserRepository userRepository,
            JdbcTemplate jdbcTemplate,
            AuditLogService auditLogService) {

        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditLogService = auditLogService;
    }

    private void validateTargetRecord(
            Long villageId,
            ReviewRecordType recordType,
            Long recordId) {

        String sql = switch (recordType) {
            case VILLAGE ->
                    "SELECT id FROM villages WHERE id = ?";
            case HISTORICAL_EVENT ->
                    "SELECT village_id FROM historical_events WHERE id = ?";
            case LANDMARK ->
                    "SELECT village_id FROM landmarks WHERE id = ?";
        };

        Long actualVillageId;

        try {
            actualVillageId = jdbcTemplate.queryForObject(
                    sql,
                    Long.class,
                    recordId
            );
        } catch (EmptyResultDataAccessException exception) {
            throw new IllegalArgumentException("Target record not found");
        }

        if (!actualVillageId.equals(villageId)) {
            throw new IllegalArgumentException(
                    "The record does not belong to the specified village"
            );
        }
    }

    private void updateVerificationStatus(
            ReviewRecordType recordType,
            Long recordId,
            ReviewDecision decision) {

        String status = switch (decision) {
            case APPROVED -> "VERIFIED";
            case REJECTED -> "REJECTED";
            case NEEDS_CHANGES -> "PENDING";
        };

        String sql = switch (recordType) {
            case VILLAGE ->
                    "UPDATE villages SET verification_status = ? WHERE id = ?";
            case HISTORICAL_EVENT ->
                    "UPDATE historical_events SET verification_status = ? WHERE id = ?";
            case LANDMARK ->
                    "UPDATE landmarks SET verification_status = ? WHERE id = ?";
        };

        jdbcTemplate.update(sql, status, recordId);
    }

    @Transactional
    public VerificationReviewResponse createReview(
            CreateVerificationReviewRequest request) {

        validateTargetRecord(
                request.getVillageId(),
                request.getRecordType(),
                request.getRecordId()
        );

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User reviewer = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("Reviewer not found"));

        VerificationReview review = new VerificationReview();

        review.setVillageId(request.getVillageId());
        review.setRecordType(request.getRecordType().name());
        review.setRecordId(request.getRecordId());
        review.setReviewedByUserId(reviewer.getId());
        review.setDecision(request.getDecision().name());
        review.setReviewNote(request.getReviewNote());

        VerificationReview savedReview = reviewRepository.save(review);

        updateVerificationStatus(
                request.getRecordType(),
                request.getRecordId(),
                request.getDecision()
        );

        String newStatus = switch (request.getDecision()) {
            case APPROVED -> "VERIFIED";
            case REJECTED -> "REJECTED";
            case NEEDS_CHANGES -> "PENDING";
        };

        auditLogService.logAction(
                request.getRecordType().name(),
                request.getRecordId(),
                "VERIFICATION_REVIEW",
                null,
                "{\"decision\":\"" + request.getDecision().name()
                        + "\",\"verificationStatus\":\"" + newStatus + "\"}",
                null
        );

        return new VerificationReviewResponse(
                savedReview.getId(),
                savedReview.getVillageId(),
                savedReview.getRecordType(),
                savedReview.getRecordId(),
                savedReview.getReviewedByUserId(),
                savedReview.getDecision(),
                savedReview.getReviewNote(),
                savedReview.getReviewedAt()
        );
    }

    public List<VerificationReviewResponse> getAllReviews() {

        return reviewRepository.findAll()
                .stream()
                .map(review -> new VerificationReviewResponse(
                        review.getId(),
                        review.getVillageId(),
                        review.getRecordType(),
                        review.getRecordId(),
                        review.getReviewedByUserId(),
                        review.getDecision(),
                        review.getReviewNote(),
                        review.getReviewedAt()
                ))
                .toList();
    }

    public VerificationReviewResponse getReviewById(Long id) {

        VerificationReview review = reviewRepository.findById(id)
                .orElseThrow(() ->
                        new ReviewNotFoundException("Review not found"));

        return new VerificationReviewResponse(
                review.getId(),
                review.getVillageId(),
                review.getRecordType(),
                review.getRecordId(),
                review.getReviewedByUserId(),
                review.getDecision(),
                review.getReviewNote(),
                review.getReviewedAt()
        );
    }
}
