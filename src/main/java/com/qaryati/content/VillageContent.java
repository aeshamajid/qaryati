package com.qaryati.content;

import com.qaryati.source.Source;
import jakarta.persistence.*;

/**
 * Shared fields for all village content records (population, history, events,
 * landmarks, heritage, economic activities, facilities).
 * Every record belongs to one village, references its source, and carries a verification status.
 */
@MappedSuperclass
public abstract class VillageContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "village_id", nullable = false, updatable = false)
    private Long villageId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private Source source;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    /** Any edit invalidates the previous review, so the record must be verified again. */
    public void markPendingReview() {
        this.verificationStatus = VerificationStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public Long getVillageId() {
        return villageId;
    }

    public void setVillageId(Long villageId) {
        this.villageId = villageId;
    }

    public Source getSource() {
        return source;
    }

    public void setSource(Source source) {
        this.source = source;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }
}