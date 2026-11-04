package com.qaryati.economy;

import com.qaryati.content.VerificationStatus;

public record EconomicActivityResponse(
        Long id,
        Long villageId,
        String name,
        ActivityType activityType,
        String description,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus
) {

    public static EconomicActivityResponse from(EconomicActivity activity) {
        return new EconomicActivityResponse(
                activity.getId(),
                activity.getVillageId(),
                activity.getName(),
                activity.getActivityType(),
                activity.getDescription(),
                activity.getSource().getId(),
                activity.getSource().getTitle(),
                activity.getVerificationStatus()
        );
    }
}