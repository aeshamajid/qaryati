package com.qaryati.landmark;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record LandmarkRequest(
        @NotBlank(message = "name is required")
        @Size(max = 200, message = "name must not exceed 200 characters")
        String name,

        @NotNull(message = "landmarkType is required")
        LandmarkType landmarkType,

        @Size(max = 10000, message = "description must not exceed 10000 characters")
        String description,

        // Optional, but latitude and longitude must be sent together (checked in the service)
        @DecimalMin(value = "-90.0", message = "latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "latitude must be between -90 and 90")
        @Digits(integer = 3, fraction = 6, message = "latitude allows at most 6 decimal places")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "longitude must be between -180 and 180")
        @Digits(integer = 3, fraction = 6, message = "longitude allows at most 6 decimal places")
        BigDecimal longitude,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}