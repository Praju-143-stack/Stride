package com.virtualrun.platform.community;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "community_activities")
public class CommunityActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ActivityCategory category;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "activity_date", nullable = false)
    private LocalDate activityDate;

    @Column(name = "start_time", nullable = false, length = 20)
    private String startTime;

    @Column(nullable = false, length = 200)
    private String location;

    @Column(name = "water_body_name", length = 150)
    private String waterBodyName;

    @Column(name = "meeting_point", length = 250)
    private String meetingPoint;

    @Column(name = "safety_instructions", length = 1500)
    private String safetyInstructions;

    @Column(name = "organizer_name", nullable = false, length = 120)
    private String organizerName;

    @Column(name = "organizer_contact", nullable = false, length = 160)
    private String organizerContact;

    @Column(name = "image_path", length = 500)
    private String imagePath;

    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity;

    private Double latitude;
    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActivityStatus status = ActivityStatus.OPEN;

    @Column(nullable = false)
    private boolean featured = false;

    @Column(name = "total_trees_planted", nullable = false)
    private Integer totalTreesPlanted = 0;

    @Column(name = "total_waste_collected_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalWasteCollectedKg = BigDecimal.ZERO;

    @Column(name = "cleanup_summary", length = 1000)
    private String cleanupSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public ActivityCategory getCategory() { return category; }
    public void setCategory(ActivityCategory category) { this.category = category; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getActivityDate() { return activityDate; }
    public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getWaterBodyName() { return waterBodyName; }
    public void setWaterBodyName(String waterBodyName) { this.waterBodyName = waterBodyName; }
    public String getMeetingPoint() { return meetingPoint; }
    public void setMeetingPoint(String meetingPoint) { this.meetingPoint = meetingPoint; }
    public String getSafetyInstructions() { return safetyInstructions; }
    public void setSafetyInstructions(String safetyInstructions) { this.safetyInstructions = safetyInstructions; }
    public String getOrganizerName() { return organizerName; }
    public void setOrganizerName(String organizerName) { this.organizerName = organizerName; }
    public String getOrganizerContact() { return organizerContact; }
    public void setOrganizerContact(String organizerContact) { this.organizerContact = organizerContact; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public Integer getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(Integer maxCapacity) { this.maxCapacity = maxCapacity; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public ActivityStatus getStatus() { return status; }
    public void setStatus(ActivityStatus status) { this.status = status; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public Integer getTotalTreesPlanted() { return totalTreesPlanted; }
    public void setTotalTreesPlanted(Integer totalTreesPlanted) { this.totalTreesPlanted = totalTreesPlanted; }
    public BigDecimal getTotalWasteCollectedKg() { return totalWasteCollectedKg; }
    public void setTotalWasteCollectedKg(BigDecimal totalWasteCollectedKg) { this.totalWasteCollectedKg = totalWasteCollectedKg; }
    public String getCleanupSummary() { return cleanupSummary; }
    public void setCleanupSummary(String cleanupSummary) { this.cleanupSummary = cleanupSummary; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
