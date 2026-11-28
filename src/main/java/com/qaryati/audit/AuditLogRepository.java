
package com.qaryati.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByActorUserId(Long actorUserId);

    List<AuditLog> findByEntityTypeAndEntityId(
            String entityType, Long entityId);

    List<AuditLog> findByAction(String action);
}
