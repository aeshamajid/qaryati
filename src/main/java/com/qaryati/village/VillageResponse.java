
package com.qaryati.village;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VillageResponse(
        Long id,
        Long governorateId,
        String nameAr,
        String nameEn,
        String nameOrigin,
        Long identitySourceId,
        Long nameOriginSourceId,
        String localAuthority,
        Long administrativeSourceId,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        Long locationSourceId,
        String verificationStatus,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
