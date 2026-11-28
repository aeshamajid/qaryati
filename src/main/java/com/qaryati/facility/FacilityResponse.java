package com.qaryati.facility;

import com.qaryati.content.VerificationStatus;

public record FacilityResponse(
        Long id,
        Long villageId,
        String name,
        FacilityType facilityType,
        String description,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus
) {

    public static FacilityResponse from(Facility facility) {
        return new FacilityResponse(
                facility.getId(),
                facility.getVillageId(),
                facility.getName(),
                facility.getFacilityType(),
                facility.getDescription(),
                facility.getSource().getId(),
                facility.getSource().getTitle(),
                facility.getVerificationStatus()
        );
    }
}