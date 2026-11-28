
package com.qaryati.villagename;

public record VillageNameResponse(
        Long id,
        Long villageId,
        String name,
        String nameType,
        Long sourceId,
        String verificationStatus
) {
}
