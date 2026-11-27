package com.qaryati.landmark;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * A notable place in a village (spring, archaeological site, traditional building, ...).
 * Coordinates are optional, but must be provided together (enforced in the service and the database).
 */
@Entity
@Table(name = "landmarks")
public class Landmark extends VillageContent {

    @Column(nullable = false, length = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "landmark_type", nullable = false, length = 50)
    private LandmarkType landmarkType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LandmarkType getLandmarkType() {
        return landmarkType;
    }

    public void setLandmarkType(LandmarkType landmarkType) {
        this.landmarkType = landmarkType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }
}