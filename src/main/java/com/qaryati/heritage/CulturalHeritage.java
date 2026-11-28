package com.qaryati.heritage;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

/** A documented cultural characteristic of a village (craft, food, practice, ...). */
@Entity
@Table(name = "cultural_heritage")
public class CulturalHeritage extends VillageContent {

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "heritage_type", nullable = false, length = 50)
    private HeritageType heritageType;

    @Column(columnDefinition = "TEXT")
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public HeritageType getHeritageType() {
        return heritageType;
    }

    public void setHeritageType(HeritageType heritageType) {
        this.heritageType = heritageType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}