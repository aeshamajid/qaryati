package com.qaryati.history;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VillageHistoryRepository extends JpaRepository<VillageHistory, Long> {

    @EntityGraph(attributePaths = "source")
    Optional<VillageHistory> findByVillageId(Long villageId);
}
