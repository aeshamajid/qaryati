package com.qaryati.landmark;

import com.qaryati.content.VerificationStatus;

import java.math.BigDecimal;

public record LandmarkResponse(
        Long id,
        Long villageId,
        String name,
        LandmarkType landmarkType,
        String description,
        BigDecimal latitude,
        BigDecimal longitude,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus
) {

    public static LandmarkResponse from(Landmark landmark) {
        return new LandmarkResponse(
                landmark.getId(),
                landmark.getVillageId(),
                landmark.getName(),
                landmark.getLandmarkType(),
                landmark.getDescription(),
                landmark.getLatitude(),
                landmark.getLongitude(),
                landmark.getSource().getId(),
                landmark.getSource().getTitle(),
                landmark.getVerificationStatus()
        );
    }
}