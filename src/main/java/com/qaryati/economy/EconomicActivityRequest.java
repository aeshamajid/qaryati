package com.qaryati.economy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EconomicActivityRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must not exceed 150 characters")
        String name,

        @NotNull(message = "activityType is required")
        ActivityType activityType,

        @Size(max = 10000, message = "description must not exceed 10000 characters")
        String description,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}