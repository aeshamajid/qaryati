
package com.qaryati.nearbyplace;

import java.math.BigDecimal;

public record NearbyPlaceResponse(
        Long id,
        Long villageId,
        Long nearbyVillageId,
        String placeName,
        String placeType,
        String direction,
        BigDecimal distanceKm,
        Long sourceId,
        String verificationStatus
) {
}
