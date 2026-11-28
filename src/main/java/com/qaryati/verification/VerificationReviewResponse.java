package com.qaryati.verification;

import java.time.LocalDateTime;

public class VerificationReviewResponse {

    private Long id;
    private Long villageId;
    private String recordType;
    private Long recordId;
    private Long reviewedByUserId;
    private String decision;
    private String reviewNote;
    private LocalDateTime reviewedAt;

    public VerificationReviewResponse(
            Long id,
            Long villageId,
            String recordType,
            Long recordId,
            Long reviewedByUserId,
            String decision,
            String reviewNote,
            LocalDateTime reviewedAt) {

        this.id = id;
        this.villageId = villageId;
        this.recordType = recordType;
        this.recordId = recordId;
        this.reviewedByUserId = reviewedByUserId;
        this.decision = decision;
        this.reviewNote = reviewNote;
        this.reviewedAt = reviewedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getVillageId() {
        return villageId;
    }

    public String getRecordType() {
        return recordType;
    }

    public Long getRecordId() {
        return recordId;
    }

    public Long getReviewedByUserId() {
        return reviewedByUserId;
    }

    public String getDecision() {
        return decision;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }
}