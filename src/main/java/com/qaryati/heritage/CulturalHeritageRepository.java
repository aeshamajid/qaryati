package com.qaryati.heritage;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CulturalHeritageRepository extends JpaRepository<CulturalHeritage, Long> {

    @EntityGraph(attributePaths = "source")
    List<CulturalHeritage> findByVillageIdOrderByNameAsc(Long villageId);

    @EntityGraph(attributePaths = "source")
    List<CulturalHeritage> findByVillageIdAndHeritageTypeOrderByNameAsc(Long villageId, HeritageType heritageType);

    @EntityGraph(attributePaths = "source")
    Optional<CulturalHeritage> findByIdAndVillageId(Long id, Long villageId);
}