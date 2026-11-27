
package com.qaryati.village;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "villages")
public class Village {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "governorate_id", nullable = false)
    private com.qaryati.governorate.Governorate governorate;

    @Column(name = "name_ar", nullable = false, length = 150)
    private String nameAr;

    @Column(name = "name_en", length = 150)
    private String nameEn;

    @Column(name = "name_origin", columnDefinition = "TEXT")
    private String nameOrigin;

    @Column(name = "identity_source_id")
    private Long identitySourceId;

    @Column(name = "name_origin_source_id")
    private Long nameOriginSourceId;

    @Column(name = "local_authority", length = 150)
    private String localAuthority;

    @Column(name = "administrative_source_id")
    private Long administrativeSourceId;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "location_description", columnDefinition = "TEXT")
    private String locationDescription;

    @Column(name = "location_source_id")
    private Long locationSourceId;

    @Column(name = "verification_status", nullable = false, length = 20)
    private String verificationStatus = "PENDING";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Village() {
    }

    public Long getId() {
        return id;
    }

    public com.qaryati.governorate.Governorate getGovernorate() {
        return governorate;
    }

    public void setGovernorate(com.qaryati.governorate.Governorate governorate) {
        this.governorate = governorate;
    }

    public String getNameAr() {
        return nameAr;
    }

    public void setNameAr(String nameAr) {
        this.nameAr = nameAr;
    }

    public String getNameEn() {
        return nameEn;
    }

    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    public String getNameOrigin() {
        return nameOrigin;
    }

    public void setNameOrigin(String nameOrigin) {
        this.nameOrigin = nameOrigin;
    }

    public Long getIdentitySourceId() {
        return identitySourceId;
    }

    public void setIdentitySourceId(Long identitySourceId) {
        this.identitySourceId = identitySourceId;
    }

    public Long getNameOriginSourceId() {
        return nameOriginSourceId;
    }

    public void setNameOriginSourceId(Long nameOriginSourceId) {
        this.nameOriginSourceId = nameOriginSourceId;
    }

    public String getLocalAuthority() {
        return localAuthority;
    }

    public void setLocalAuthority(String localAuthority) {
        this.localAuthority = localAuthority;
    }

    public Long getAdministrativeSourceId() {
        return administrativeSourceId;
    }

    public void setAdministrativeSourceId(Long administrativeSourceId) {
        this.administrativeSourceId = administrativeSourceId;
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

    public String getLocationDescription() {
        return locationDescription;
    }

    public void setLocationDescription(String locationDescription) {
        this.locationDescription = locationDescription;
    }

    public Long getLocationSourceId() {
        return locationSourceId;
    }

    public void setLocationSourceId(Long locationSourceId) {
        this.locationSourceId = locationSourceId;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(String verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
