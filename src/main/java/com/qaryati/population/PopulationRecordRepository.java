package com.qaryati.population;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PopulationRecordRepository extends JpaRepository<PopulationRecord, Long> {

    @EntityGraph(attributePaths = "source")
    List<PopulationRecord> findByVillageIdOrderByReferenceYearAsc(Long villageId);

    @EntityGraph(attributePaths = "source")
    Optional<PopulationRecord> findByIdAndVillageId(Long id, Long villageId);

    boolean existsByVillageIdAndReferenceYearAndRecordTypeAndSourceId(
            Long villageId, Integer referenceYear, RecordType recordType, Long sourceId);

    boolean existsByVillageIdAndReferenceYearAndRecordTypeAndSourceIdAndIdNot(
            Long villageId, Integer referenceYear, RecordType recordType, Long sourceId, Long id);

    // TODO: replace with VillageRepository.existsById once the village module is merged
    @Query(value = "SELECT EXISTS (SELECT 1 FROM villages WHERE id = :villageId)", nativeQuery = true)
    boolean villageExists(@Param("villageId") Long villageId);
}