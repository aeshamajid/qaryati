package com.qaryati.facility;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

    @EntityGraph(attributePaths = "source")
    List<Facility> findByVillageIdOrderByNameAsc(Long villageId);

    @EntityGraph(attributePaths = "source")
    List<Facility> findByVillageIdAndFacilityTypeOrderByNameAsc(Long villageId, FacilityType facilityType);

    @EntityGraph(attributePaths = "source")
    Optional<Facility> findByIdAndVillageId(Long id, Long villageId);
}