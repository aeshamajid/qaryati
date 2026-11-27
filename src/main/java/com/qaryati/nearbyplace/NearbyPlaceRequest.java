
package com.qaryati.nearbyplace;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record NearbyPlaceRequest(

        @NotNull(message = "Village ID is required")
        Long villageId,

        Long nearbyVillageId,

        @NotBlank(message = "Place name is required")
        @Size(max = 150, message = "Place name must not exceed 150 characters")
        String placeName,

        @NotBlank(message = "Place type is required")
        @Size(max = 30, message = "Place type must not exceed 30 characters")
        String placeType,

        @Size(max = 30, message = "Direction must not exceed 30 characters")
        String direction,

        @DecimalMin(value = "0.0", message = "Distance cannot be negative")
        @Digits(integer = 5, fraction = 2)
        BigDecimal distanceKm,

        @NotNull(message = "Source ID is required")
        Long sourceId

) {
}
