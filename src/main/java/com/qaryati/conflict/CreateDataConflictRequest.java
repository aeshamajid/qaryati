
package com.qaryati.conflict;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateDataConflictRequest {

    @NotNull
    private Long villageId;

    @NotBlank
    @Size(max = 100)
    private String fieldName;

    @Size(max = 50)
    private String recordType;

    private Long recordId;

    @NotBlank
    private String description;

    @NotBlank
    private String firstValue;

    @NotBlank
    private String secondValue;

    @NotNull
    private Long firstSourceId;

    @NotNull
    private Long secondSourceId;

    public Long getVillageId() {
        return villageId;
    }

    public void setVillageId(Long villageId) {
        this.villageId = villageId;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getRecordType() {
        return recordType;
    }

    public void setRecordType(String recordType) {
        this.recordType = recordType;
    }

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFirstValue() {
        return firstValue;
    }

    public void setFirstValue(String firstValue) {
        this.firstValue = firstValue;
    }

    public String getSecondValue() {
        return secondValue;
    }

    public void setSecondValue(String secondValue) {
        this.secondValue = secondValue;
    }

    public Long getFirstSourceId() {
        return firstSourceId;
    }

    public void setFirstSourceId(Long firstSourceId) {
        this.firstSourceId = firstSourceId;
    }

    public Long getSecondSourceId() {
        return secondSourceId;
    }

    public void setSecondSourceId(Long secondSourceId) {
        this.secondSourceId = secondSourceId;
    }
}
