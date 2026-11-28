package com.qaryati.population;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record PopulationRecordRequest(
        @NotNull(message = "referenceYear is required")
        @Min(value = 1, message = "referenceYear must be positive")
        Integer referenceYear,

        @NotNull(message = "populationCount is required")
        @PositiveOrZero(message = "populationCount cannot be negative")
        Integer populationCount,

        @NotNull(message = "recordType is required")
        RecordType recordType,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}