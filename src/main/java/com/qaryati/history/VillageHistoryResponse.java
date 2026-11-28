package com.qaryati.history;

import com.qaryati.content.VerificationStatus;

import java.time.LocalDateTime;

public record VillageHistoryResponse(
        Long id,
        Long villageId,
        String overview,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus,
        LocalDateTime updatedAt
) {

    public static VillageHistoryResponse from(VillageHistory history) {
        return new VillageHistoryResponse(
                history.getId(),
                history.getVillageId(),
                history.getOverview(),
                history.getSource().getId(),
                history.getSource().getTitle(),
                history.getVerificationStatus(),
                history.getUpdatedAt()
        );
    }
}