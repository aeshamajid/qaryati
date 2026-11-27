package com.qaryati.history;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VillageHistoryRequest(
        @NotBlank(message = "overview is required")
        @Size(max = 20000, message = "overview must not exceed 20000 characters")
        String overview,

        @NotNull(message = "sourceId is required")
        Long sourceId
) {
}