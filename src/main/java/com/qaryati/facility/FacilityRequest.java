package com.qaryati.facility;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FacilityRequest(
        @NotBlank(message = "name is required")
        @Size(max = 200, message = "name must not exceed 200 characters")
        String name,

        @NotNull(message = "facilityType is required")
        FacilityType facilityType,

        @Size(max = 10000, message = "description must not exceed 10000 characters")
        String description,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}