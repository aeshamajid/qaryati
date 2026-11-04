
package com.qaryati.village;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record VillageRequest(

        @NotNull(message = "Governorate ID is required")
        Long governorateId,

        @NotBlank(message = "Arabic village name is required")
        @Size(max = 150)
        String nameAr,

        @Size(max = 150)
        String nameEn,

        String nameOrigin,

        Long identitySourceId,

        Long nameOriginSourceId,

        @Size(max = 150)
        String localAuthority,

        Long administrativeSourceId,

        @DecimalMin(value = "-90.0")
        @DecimalMax(value = "90.0")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0")
        @DecimalMax(value = "180.0")
        BigDecimal longitude,

        String locationDescription,

        Long locationSourceId

) {}
