package com.qaryati.economy;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

/** An important economic characteristic of a village (crop, craft, industry, ...). */
@Entity
@Table(name = "economic_activities")
public class EconomicActivity extends VillageContent {

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private ActivityType activityType;

    @Column(columnDefinition = "TEXT")
    private String description;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(ActivityType activityType) {
        this.activityType = activityType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}