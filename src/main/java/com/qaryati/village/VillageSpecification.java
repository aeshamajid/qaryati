
package com.qaryati.village;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public class VillageSpecification {

    private VillageSpecification() {
    }

    public static Specification<Village> hasName(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return cb.conjunction();
            }

            String pattern = "%" +
                    search.trim().toLowerCase(Locale.ROOT) + "%";

            return cb.or(
                    cb.like(cb.lower(root.get("nameAr")), pattern),
                    cb.like(cb.lower(root.get("nameEn")), pattern)
            );
        };
    }

    public static Specification<Village> hasGovernorate(Long governorateId) {
        return (root, query, cb) -> {
            if (governorateId == null) {
                return cb.conjunction();
            }

            return cb.equal(
                    root.get("governorate").get("id"),
                    governorateId
            );
        };
    }

    public static Specification<Village> hasVerificationStatus(String status) {
        return (root, query, cb) -> {
            if (status == null || status.isBlank()) {
                return cb.conjunction();
            }

            return cb.equal(
                    cb.upper(root.get("verificationStatus")),
                    status.trim().toUpperCase(Locale.ROOT)
            );
        };
    }
}
