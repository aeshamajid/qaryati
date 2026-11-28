package com.qaryati.population;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

@Entity
@Table(name = "population_records")
public class PopulationRecord extends VillageContent {

    @Column(name = "reference_year", nullable = false)
    private Integer referenceYear;

    @Column(name = "population_count", nullable = false)
    private Integer populationCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "record_type", nullable = false, length = 30)
    private RecordType recordType;

    public Integer getReferenceYear() {
        return referenceYear;
    }

    public void setReferenceYear(Integer referenceYear) {
        this.referenceYear = referenceYear;
    }

    public Integer getPopulationCount() {
        return populationCount;
    }

    public void setPopulationCount(Integer populationCount) {
        this.populationCount = populationCount;
    }

    public RecordType getRecordType() {
        return recordType;
    }

    public void setRecordType(RecordType recordType) {
        this.recordType = recordType;
    }
}