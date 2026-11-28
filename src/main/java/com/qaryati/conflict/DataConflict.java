
package com.qaryati.conflict;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "data_conflicts")
public class DataConflict {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "village_id", nullable = false)
    private Long villageId;

    @Column(name = "field_name", nullable = false, length = 100)
    private String fieldName;

    @Column(name = "record_type", length = 50)
    private String recordType;

    @Column(name = "record_id")
    private Long recordId;

    @Column(nullable = false)
    private String description;

    @Column(name = "first_value", nullable = false)
    private String firstValue;

    @Column(name = "second_value", nullable = false)
    private String secondValue;

    @Column(name = "first_source_id", nullable = false)
    private Long firstSourceId;

    @Column(name = "second_source_id", nullable = false)
    private Long secondSourceId;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_by_user_id")
    private Long resolvedByUserId;

    @Column(name = "resolution_note")
    private String resolutionNote;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public DataConflict() {
    }

    public Long getId() { return id; }
    public Long getVillageId() { return villageId; }
    public void setVillageId(Long villageId) { this.villageId = villageId; }

    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }

    public String getRecordType() { return recordType; }
    public void setRecordType(String recordType) { this.recordType = recordType; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getFirstValue() { return firstValue; }
    public void setFirstValue(String firstValue) { this.firstValue = firstValue; }

    public String getSecondValue() { return secondValue; }
    public void setSecondValue(String secondValue) { this.secondValue = secondValue; }

    public Long getFirstSourceId() { return firstSourceId; }
    public void setFirstSourceId(Long firstSourceId) { this.firstSourceId = firstSourceId; }

    public Long getSecondSourceId() { return secondSourceId; }
    public void setSecondSourceId(Long secondSourceId) { this.secondSourceId = secondSourceId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public Long getResolvedByUserId() { return resolvedByUserId; }
    public void setResolvedByUserId(Long resolvedByUserId) { this.resolvedByUserId = resolvedByUserId; }

    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
