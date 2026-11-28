
package com.qaryati.conflict;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DataConflictRepository
        extends JpaRepository<DataConflict, Long> {

    List<DataConflict> findByVillageId(Long villageId);

    List<DataConflict> findByStatus(String status);

    List<DataConflict> findByVillageIdAndStatus(
            Long villageId,
            String status
    );
}
