
package com.qaryati.conflict;

import java.time.LocalDateTime;

public class DataConflictResponse {

    private Long id;
    private Long villageId;
    private String fieldName;
    private String recordType;
    private Long recordId;
    private String description;
    private String firstValue;
    private String secondValue;
    private Long firstSourceId;
    private Long secondSourceId;
    private String status;
    private LocalDateTime createdAt;
    private Long resolvedByUserId;
    private String resolutionNote;
    private LocalDateTime resolvedAt;

    public DataConflictResponse(
            Long id,
            Long villageId,
            String fieldName,
            String recordType,
            Long recordId,
            String description,
            String firstValue,
            String secondValue,
            Long firstSourceId,
            Long secondSourceId,
            String status,
            LocalDateTime createdAt,
            Long resolvedByUserId,
            String resolutionNote,
            LocalDateTime resolvedAt) {

        this.id = id;
        this.villageId = villageId;
        this.fieldName = fieldName;
        this.recordType = recordType;
        this.recordId = recordId;
        this.description = description;
        this.firstValue = firstValue;
        this.secondValue = secondValue;
        this.firstSourceId = firstSourceId;
        this.secondSourceId = secondSourceId;
        this.status = status;
        this.createdAt = createdAt;
        this.resolvedByUserId = resolvedByUserId;
        this.resolutionNote = resolutionNote;
        this.resolvedAt = resolvedAt;
    }

    public Long getId() { return id; }
    public Long getVillageId() { return villageId; }
    public String getFieldName() { return fieldName; }
    public String getRecordType() { return recordType; }
    public Long getRecordId() { return recordId; }
    public String getDescription() { return description; }
    public String getFirstValue() { return firstValue; }
    public String getSecondValue() { return secondValue; }
    public Long getFirstSourceId() { return firstSourceId; }
    public Long getSecondSourceId() { return secondSourceId; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public Long getResolvedByUserId() { return resolvedByUserId; }
    public String getResolutionNote() { return resolutionNote; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
}
