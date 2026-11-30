
package com.qaryati.audit;

import com.qaryati.user.User;
import com.qaryati.user.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void logAction(
            String entityType,
            Long entityId,
            String action,
            String oldValues,
            String newValues,
            String requestId) {

        AuditLog log = new AuditLog();

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName())) {

            User actor = userRepository.findByEmail(authentication.getName())
                    .orElse(null);

            if (actor != null) {
                log.setActorUserId(actor.getId());
            }
        }

        // Get request ID from the current HTTP request
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();

            String currentRequestId =
                    (String) request.getAttribute("requestId");

            if (currentRequestId != null) {
                requestId = currentRequestId;
            }
        }

        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValues(oldValues);
        log.setNewValues(newValues);
        log.setRequestId(requestId);

        auditLogRepository.save(log);
    }
}
