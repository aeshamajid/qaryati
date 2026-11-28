
package com.qaryati.nearbyplace;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NearbyPlaceRepository
        extends JpaRepository<NearbyPlace, Long> {

    List<NearbyPlace> findByVillageId(Long villageId);
}
