package com.qaryati.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HistoricalEventRequest(
        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must not exceed 200 characters")
        String title,

        @NotBlank(message = "description is required")
        @Size(max = 10000, message = "description must not exceed 10000 characters")
        String description,

        // Optional: some events are documented without an exact year. Negative values mean BCE.
        Integer eventYear,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}