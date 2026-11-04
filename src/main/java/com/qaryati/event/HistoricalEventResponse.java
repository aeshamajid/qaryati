package com.qaryati.event;

import com.qaryati.content.VerificationStatus;

public record HistoricalEventResponse(
        Long id,
        Long villageId,
        String title,
        String description,
        Integer eventYear,
        Long sourceId,
        String sourceTitle,
        VerificationStatus verificationStatus
) {

    public static HistoricalEventResponse from(HistoricalEvent event) {
        return new HistoricalEventResponse(
                event.getId(),
                event.getVillageId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventYear(),
                event.getSource().getId(),
                event.getSource().getTitle(),
                event.getVerificationStatus()
        );
    }
}