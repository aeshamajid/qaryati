package com.qaryati.heritage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CulturalHeritageRequest(
        @NotBlank(message = "name is required")
        @Size(max = 200, message = "name must not exceed 200 characters")
        String name,

        @NotNull(message = "heritageType is required")
        HeritageType heritageType,

        @Size(max = 10000, message = "description must not exceed 10000 characters")
        String description,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}