package com.qaryati.landmark;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LandmarkRepository extends JpaRepository<Landmark, Long> {

    @EntityGraph(attributePaths = "source")
    List<Landmark> findByVillageIdOrderByNameAsc(Long villageId);

    @EntityGraph(attributePaths = "source")
    List<Landmark> findByVillageIdAndLandmarkTypeOrderByNameAsc(Long villageId, LandmarkType landmarkType);

    @EntityGraph(attributePaths = "source")
    Optional<Landmark> findByIdAndVillageId(Long id, Long villageId);
}