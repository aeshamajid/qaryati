package com.qaryati.content;

import com.qaryati.audit.AuditLogService;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Records create, update and delete operations on village content in the audit log.
 * The acting user is resolved by AuditLogService from the security context,
 * and old/new values are stored as JSON snapshots of the API responses.
 */
@Component
public class ContentAuditor {

    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";

    private final AuditLogService auditLogService;
    private final JsonMapper jsonMapper;

    public ContentAuditor(AuditLogService auditLogService, JsonMapper jsonMapper) {
        this.auditLogService = auditLogService;
        this.jsonMapper = jsonMapper;
    }

    public void created(String entityType, Long entityId, Object newState) {
        auditLogService.logAction(entityType, entityId, CREATE, null, toJson(newState), null);
    }

    public void updated(String entityType, Long entityId, Object oldState, Object newState) {
        auditLogService.logAction(entityType, entityId, UPDATE, toJson(oldState), toJson(newState), null);
    }

    public void deleted(String entityType, Long entityId, Object oldState) {
        auditLogService.logAction(entityType, entityId, DELETE, toJson(oldState), null, null);
    }

    private String toJson(Object state) {
        return (state == null) ? null : jsonMapper.writeValueAsString(state);
    }
}