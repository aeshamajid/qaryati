package com.qaryati.verification;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VerificationReviewRepository
        extends JpaRepository<VerificationReview, Long> {

    List<VerificationReview> findByVillageId(Long villageId);

    List<VerificationReview> findByRecordTypeAndRecordId(
            String recordType,
            Long recordId
    );
}