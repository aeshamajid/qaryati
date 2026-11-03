
package com.qaryati.source;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sources")
public class Source {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 250)
    private String title;

    @Column(length = 200)
    private String publisher;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType;

    @Column(columnDefinition = "TEXT")
    private String url;

    @Column(name = "citation_details", columnDefinition = "TEXT")
    private String citationDetails;

    @Column(name = "publication_year")
    private Integer publicationYear;

    @Column(name = "accessed_at")
    private LocalDateTime accessedAt;

    public Source() {
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getCitationDetails() {
        return citationDetails;
    }

    public void setCitationDetails(String citationDetails) {
        this.citationDetails = citationDetails;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public LocalDateTime getAccessedAt() {
        return accessedAt;
    }

    public void setAccessedAt(LocalDateTime accessedAt) {
        this.accessedAt = accessedAt;
    }
}
