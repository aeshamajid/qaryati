
package com.qaryati.conflict;

import com.qaryati.audit.AuditLogService;
import com.qaryati.user.User;
import com.qaryati.user.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DataConflictService {

    private final DataConflictRepository conflictRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public DataConflictService(
            DataConflictRepository conflictRepository,
            UserRepository userRepository,
            AuditLogService auditLogService) {

        this.conflictRepository = conflictRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public DataConflictResponse createConflict(
            CreateDataConflictRequest request) {

        DataConflict conflict = new DataConflict();

        conflict.setVillageId(request.getVillageId());
        conflict.setFieldName(request.getFieldName());
        conflict.setRecordType(request.getRecordType());
        conflict.setRecordId(request.getRecordId());
        conflict.setDescription(request.getDescription());
        conflict.setFirstValue(request.getFirstValue());
        conflict.setSecondValue(request.getSecondValue());
        conflict.setFirstSourceId(request.getFirstSourceId());
        conflict.setSecondSourceId(request.getSecondSourceId());
        conflict.setStatus("OPEN");

        DataConflict saved = conflictRepository.save(conflict);

        auditLogService.logAction(
                "DATA_CONFLICT",
                saved.getId(),
                "CREATE_CONFLICT",
                null,
                "{\"villageId\":" + saved.getVillageId()
                        + ",\"fieldName\":\"" + escape(saved.getFieldName())
                        + "\",\"status\":\"OPEN\"}",
                null
        );

        return toResponse(saved);
    }

    public List<DataConflictResponse> getAllConflicts() {
        return conflictRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public DataConflictResponse getConflictById(Long id) {

        DataConflict conflict = conflictRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conflict not found"));

        return toResponse(conflict);
    }

    public List<DataConflictResponse> getConflictsByVillage(
            Long villageId) {

        return conflictRepository.findByVillageId(villageId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<DataConflictResponse> getConflictsByStatus(
            String status) {

        return conflictRepository.findByStatus(status.toUpperCase())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<DataConflictResponse> getConflictsByVillageAndStatus(
            Long villageId,
            String status) {

        return conflictRepository
                .findByVillageIdAndStatus(
                        villageId,
                        status.toUpperCase()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DataConflictResponse resolveConflict(
            Long id,
            ResolveDataConflictRequest request) {

        DataConflict conflict = conflictRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conflict not found"));

        if (!conflict.getStatus().equals("OPEN")) {
            throw new IllegalArgumentException(
                    "Conflict is already resolved"
            );
        }

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        User resolver = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        String oldValues = "{\"status\":\"" + conflict.getStatus() + "\"}";

        conflict.setStatus("RESOLVED");
        conflict.setResolvedByUserId(resolver.getId());
        conflict.setResolutionNote(request.getResolutionNote());
        conflict.setResolvedAt(LocalDateTime.now());

        DataConflict resolved = conflictRepository.save(conflict);

        String newValues = "{\"status\":\"RESOLVED\",\"resolutionNote\":\""
                + escape(resolved.getResolutionNote()) + "\"}";

        auditLogService.logAction(
                "DATA_CONFLICT",
                resolved.getId(),
                "RESOLVE_CONFLICT",
                oldValues,
                newValues,
                null
        );

        return toResponse(resolved);
    }

    private DataConflictResponse toResponse(DataConflict conflict) {

        return new DataConflictResponse(
                conflict.getId(),
                conflict.getVillageId(),
                conflict.getFieldName(),
                conflict.getRecordType(),
                conflict.getRecordId(),
                conflict.getDescription(),
                conflict.getFirstValue(),
                conflict.getSecondValue(),
                conflict.getFirstSourceId(),
                conflict.getSecondSourceId(),
                conflict.getStatus(),
                conflict.getCreatedAt(),
                conflict.getResolvedByUserId(),
                conflict.getResolutionNote(),
                conflict.getResolvedAt()
        );
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
