package com.qaryati.history;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Historical overview of a village. Each village has at most one overview
 * (enforced by the UNIQUE constraint on village_id).
 */
@Entity
@Table(name = "village_history")
public class VillageHistory extends VillageContent {

    @Column(nullable = false, columnDefinition = "TEXT")
    private String overview;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}