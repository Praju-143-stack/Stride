package com.virtualrun.platform.safety;

import com.virtualrun.platform.gps.GpsRun;
import com.virtualrun.platform.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "emergency_incidents")
public class EmergencyIncident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private User participant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gps_run_id")
    private GpsRun gpsRun;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "action_type", nullable = false, length = 40)
    private String actionType;

    @Column(name = "shared_latitude")
    private Double sharedLatitude;

    @Column(name = "shared_longitude")
    private Double sharedLongitude;

    @Column(name = "location_accuracy_m")
    private Double locationAccuracyM;

    @Column(name = "location_sharing_active", nullable = false)
    private boolean locationSharingActive;

    @Column(name = "share_token", unique = true, length = 64)
    private String shareToken;

    @Column(length = 500)
    private String notes;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    void onCreate() {
        if (this.requestedAt == null) {
            this.requestedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public User getParticipant() {
        return participant;
    }

    public void setParticipant(User participant) {
        this.participant = participant;
    }

    public GpsRun getGpsRun() {
        return gpsRun;
    }

    public void setGpsRun(GpsRun gpsRun) {
        this.gpsRun = gpsRun;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public Double getSharedLatitude() {
        return sharedLatitude;
    }

    public void setSharedLatitude(Double sharedLatitude) {
        this.sharedLatitude = sharedLatitude;
    }

    public Double getSharedLongitude() {
        return sharedLongitude;
    }

    public void setSharedLongitude(Double sharedLongitude) {
        this.sharedLongitude = sharedLongitude;
    }

    public Double getLocationAccuracyM() {
        return locationAccuracyM;
    }

    public void setLocationAccuracyM(Double locationAccuracyM) {
        this.locationAccuracyM = locationAccuracyM;
    }

    public boolean isLocationSharingActive() {
        return locationSharingActive;
    }

    public void setLocationSharingActive(boolean locationSharingActive) {
        this.locationSharingActive = locationSharingActive;
    }

    public String getShareToken() {
        return shareToken;
    }

    public void setShareToken(String shareToken) {
        this.shareToken = shareToken;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
