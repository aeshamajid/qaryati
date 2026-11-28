package com.qaryati.verification;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateVerificationReviewRequest {

    @NotNull
    private Long villageId;

    @NotNull
    private ReviewRecordType recordType;

    @NotNull
    private Long recordId;

    @NotNull
    private ReviewDecision decision;

    @Size(max = 2000)
    private String reviewNote;

    public Long getVillageId() {
        return villageId;
    }

    public void setVillageId(Long villageId) {
        this.villageId = villageId;
    }

    public ReviewRecordType getRecordType() {
        return recordType;
    }

    public void setRecordType(ReviewRecordType recordType) {
        this.recordType = recordType;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public ReviewDecision getDecision() {
        return decision;
    }

    public void setDecision(ReviewDecision decision) {
        this.decision = decision;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }
}