package com.virtualrun.platform.gps;

import com.virtualrun.platform.event.Event;
import com.virtualrun.platform.submission.RunSubmission;
import com.virtualrun.platform.user.User;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Persists a participant's live GPS running session, step telemetry, and route points.
 */
@Entity
@Table(name = "gps_runs")
public class GpsRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private User participant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(length = 30)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GpsRunStatus status = GpsRunStatus.ACTIVE;

    @Column(name = "tracking_source", nullable = false, length = 30)
    private String trackingSource = "GPS_TRACKER";

    @Column(name = "run_date", nullable = false)
    private LocalDate runDate;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "total_duration_seconds", nullable = false)
    private Long totalDurationSeconds = 0L;

    @Column(name = "distance_km", nullable = false, precision = 7, scale = 2)
    private BigDecimal distanceKm = BigDecimal.ZERO;

    @Column(name = "average_pace", length = 32)
    private String averagePace;

    @Column(name = "estimated_steps", nullable = false)
    private Integer estimatedSteps = 0;

    @Column(name = "step_source", nullable = false, length = 30)
    private String stepSource = "UNAVAILABLE";

    @Column(name = "estimated_calories", nullable = false)
    private Integer estimatedCalories = 0;

    @Column(name = "route_points_json", columnDefinition = "LONGTEXT")
    private String routePointsJson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id")
    private RunSubmission submission;

    @Column(name = "emergency_status", nullable = false, length = 30)
    private String emergencyStatus = "NORMAL";

    @Column(name = "emergency_updated_at")
    private LocalDateTime emergencyUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.runDate == null) this.runDate = now.toLocalDate();
        if (this.startTime == null) this.startTime = now;
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getParticipant() { return participant; }
    public void setParticipant(User participant) { this.participant = participant; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public GpsRunStatus getStatus() { return status; }
    public void setStatus(GpsRunStatus status) { this.status = status; }
    public String getTrackingSource() { return trackingSource; }
    public void setTrackingSource(String trackingSource) { this.trackingSource = trackingSource; }
    public LocalDate getRunDate() { return runDate; }
    public void setRunDate(LocalDate runDate) { this.runDate = runDate; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Long getTotalDurationSeconds() { return totalDurationSeconds; }
    public void setTotalDurationSeconds(Long totalDurationSeconds) { this.totalDurationSeconds = totalDurationSeconds; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public void setDistanceKm(BigDecimal distanceKm) { this.distanceKm = distanceKm; }
    public String getAveragePace() { return averagePace; }
    public void setAveragePace(String averagePace) { this.averagePace = averagePace; }
    public Integer getEstimatedSteps() { return estimatedSteps; }
    public void setEstimatedSteps(Integer estimatedSteps) { this.estimatedSteps = estimatedSteps; }
    public String getStepSource() { return stepSource; }
    public void setStepSource(String stepSource) { this.stepSource = stepSource; }
    public Integer getEstimatedCalories() { return estimatedCalories; }
    public void setEstimatedCalories(Integer estimatedCalories) { this.estimatedCalories = estimatedCalories; }
    public String getRoutePointsJson() { return routePointsJson; }
    public void setRoutePointsJson(String routePointsJson) { this.routePointsJson = routePointsJson; }
    public RunSubmission getSubmission() { return submission; }
    public void setSubmission(RunSubmission submission) { this.submission = submission; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public String getEmergencyStatus() { return emergencyStatus; }
    public void setEmergencyStatus(String emergencyStatus) { this.emergencyStatus = emergencyStatus; }
    public LocalDateTime getEmergencyUpdatedAt() { return emergencyUpdatedAt; }
    public void setEmergencyUpdatedAt(LocalDateTime emergencyUpdatedAt) { this.emergencyUpdatedAt = emergencyUpdatedAt; }
}
