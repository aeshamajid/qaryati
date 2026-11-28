package com.qaryati.economy;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EconomicActivityRepository extends JpaRepository<EconomicActivity, Long> {

    @EntityGraph(attributePaths = "source")
    List<EconomicActivity> findByVillageIdOrderByNameAsc(Long villageId);

    @EntityGraph(attributePaths = "source")
    List<EconomicActivity> findByVillageIdAndActivityTypeOrderByNameAsc(Long villageId, ActivityType activityType);

    @EntityGraph(attributePaths = "source")
    Optional<EconomicActivity> findByIdAndVillageId(Long id, Long villageId);
}