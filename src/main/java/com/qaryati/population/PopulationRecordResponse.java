package com.qaryati.population;

public record PopulationRecordResponse(
        Long id,
        Long villageId,
        Integer referenceYear,
        Integer populationCount,
        RecordType recordType,
        Long sourceId,
        String sourceTitle,
        String verificationStatus
) {

    public static PopulationRecordResponse from(PopulationRecord record) {
        return new PopulationRecordResponse(
                record.getId(),
                record.getVillageId(),
                record.getReferenceYear(),
                record.getPopulationCount(),
                record.getRecordType(),
                record.getSource().getId(),
                record.getSource().getTitle(),
                record.getVerificationStatus()
        );
    }
}