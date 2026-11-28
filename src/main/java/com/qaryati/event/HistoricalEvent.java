package com.qaryati.event;

import com.qaryati.content.VillageContent;
import jakarta.persistence.*;

/**
 * A dated (or undated) event in a village's history, shown as a timeline entry.
 * eventYear is optional because some events are documented without an exact year;
 * negative years represent BCE dates.
 */
@Entity
@Table(name = "historical_events")
public class HistoricalEvent extends VillageContent {

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "event_year")
    private Integer eventYear;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getEventYear() {
        return eventYear;
    }

    public void setEventYear(Integer eventYear) {
        this.eventYear = eventYear;
    }
}