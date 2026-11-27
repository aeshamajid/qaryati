package com.qaryati.heritage;

import com.qaryati.content.VerificationStatus;

public record CulturalHeritageResponse(
        Long id,
        Long villageId,
        String name,
        HeritageType heritageType,
        String description,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus
) {

    public static CulturalHeritageResponse from(CulturalHeritage heritage) {
        return new CulturalHeritageResponse(
                heritage.getId(),
                heritage.getVillageId(),
                heritage.getName(),
                heritage.getHeritageType(),
                heritage.getDescription(),
                heritage.getSource().getId(),
                heritage.getSource().getTitle(),
                heritage.getVerificationStatus()
        );
    }
}