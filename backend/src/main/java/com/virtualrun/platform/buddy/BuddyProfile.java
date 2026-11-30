package com.virtualrun.platform.buddy;

import com.virtualrun.platform.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "buddy_profiles")
public class BuddyProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(name = "city_area", nullable = false, length = 140)
    private String cityArea;

    @Column(name = "preferred_distance", nullable = false, length = 80)
    private String preferredDistance;

    @Column(name = "pace_range_label", nullable = false, length = 60)
    private String paceRangeLabel;

    @Column(name = "min_pace_min_km", nullable = false, precision = 4, scale = 2)
    private BigDecimal minPaceMinKm;

    @Column(name = "max_pace_min_km", nullable = false, precision = 4, scale = 2)
    private BigDecimal maxPaceMinKm;

    @Column(name = "experience_level", nullable = false, length = 30)
    private String experienceLevel;

    @Column(name = "preferred_time", nullable = false, length = 30)
    private String preferredTime;

    @Column(name = "preferred_days", nullable = false, length = 100)
    private String preferredDays;

    @Column(length = 500)
    private String bio;

    @Column(nullable = false)
    private boolean visible = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getCityArea() {
        return cityArea;
    }

    public void setCityArea(String cityArea) {
        this.cityArea = cityArea;
    }

    public String getPreferredDistance() {
        return preferredDistance;
    }

    public void setPreferredDistance(String preferredDistance) {
        this.preferredDistance = preferredDistance;
    }

    public String getPaceRangeLabel() {
        return paceRangeLabel;
    }

    public void setPaceRangeLabel(String paceRangeLabel) {
        this.paceRangeLabel = paceRangeLabel;
    }

    public BigDecimal getMinPaceMinKm() {
        return minPaceMinKm;
    }

    public void setMinPaceMinKm(BigDecimal minPaceMinKm) {
        this.minPaceMinKm = minPaceMinKm;
    }

    public BigDecimal getMaxPaceMinKm() {
        return maxPaceMinKm;
    }

    public void setMaxPaceMinKm(BigDecimal maxPaceMinKm) {
        this.maxPaceMinKm = maxPaceMinKm;
    }

    public String getExperienceLevel() {
        return experienceLevel;
    }

    public void setExperienceLevel(String experienceLevel) {
        this.experienceLevel = experienceLevel;
    }

    public String getPreferredTime() {
        return preferredTime;
    }

    public void setPreferredTime(String preferredTime) {
        this.preferredTime = preferredTime;
    }

    public String getPreferredDays() {
        return preferredDays;
    }

    public void setPreferredDays(String preferredDays) {
        this.preferredDays = preferredDays;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
