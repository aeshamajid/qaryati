package com.qaryati.event;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HistoricalEventRepository extends JpaRepository<HistoricalEvent, Long> {

    /**
     * Village timeline: oldest first, undated events last,
     * with the source loaded in the same query to avoid N+1 selects.
     */
    @Query("""
            SELECT e FROM HistoricalEvent e
            JOIN FETCH e.source
            WHERE e.villageId = :villageId
            ORDER BY e.eventYear ASC NULLS LAST, e.id ASC
            """)
    List<HistoricalEvent> findTimeline(@Param("villageId") Long villageId);

    @EntityGraph(attributePaths = "source")
    Optional<HistoricalEvent> findByIdAndVillageId(Long id, Long villageId);
}