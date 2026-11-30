package com.virtualrun.platform.submission;

import com.virtualrun.platform.event.Event;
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
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Participant's submitted running activity and proof image awaiting or completing verification.
 */
@Entity
@Table(name = "run_submissions")
public class RunSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private User participant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 30)
    private String category;

    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal distance;

    @Column(name = "duration_seconds", nullable = false)
    private Long durationSeconds;

    @Column(name = "running_date", nullable = false)
    private LocalDate runningDate;

    @Column(name = "proof_image_path", length = 500)
    private String proofImagePath;

    @Column(length = 300)
    private String notes;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "average_pace", length = 32)
    private String averagePace;

    @Column(name = "estimated_steps")
    private Integer estimatedSteps;

    @Column(name = "step_source", length = 30)
    private String stepSource;

    @Column(name = "estimated_calories")
    private Integer estimatedCalories;

    @Column(name = "tracking_source", nullable = false, length = 30)
    private String trackingSource = "SCREENSHOT_UPLOAD";

    @Column(name = "gps_route_json", columnDefinition = "LONGTEXT")
    private String gpsRouteJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 20)
    private VerificationStatus verificationStatus = VerificationStatus.PENDING;

    @Column(name = "review_note", length = 500)
    private String reviewNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() {
        if (this.submittedAt == null) {
            this.submittedAt = LocalDateTime.now();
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

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getDistance() {
        return distance;
    }

    public void setDistance(BigDecimal distance) {
        this.distance = distance;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public LocalDate getRunningDate() {
        return runningDate;
    }

    public void setRunningDate(LocalDate runningDate) {
        this.runningDate = runningDate;
    }

    public String getProofImagePath() {
        return proofImagePath;
    }

    public void setProofImagePath(String proofImagePath) {
        this.proofImagePath = proofImagePath;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(VerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public String getAveragePace() {
        return averagePace;
    }

    public void setAveragePace(String averagePace) {
        this.averagePace = averagePace;
    }

    public Integer getEstimatedSteps() {
        return estimatedSteps;
    }

    public void setEstimatedSteps(Integer estimatedSteps) {
        this.estimatedSteps = estimatedSteps;
    }

    public String getStepSource() {
        return stepSource;
    }

    public void setStepSource(String stepSource) {
        this.stepSource = stepSource;
    }

    public Integer getEstimatedCalories() {
        return estimatedCalories;
    }

    public void setEstimatedCalories(Integer estimatedCalories) {
        this.estimatedCalories = estimatedCalories;
    }

    public String getTrackingSource() {
        return trackingSource;
    }

    public void setTrackingSource(String trackingSource) {
        this.trackingSource = trackingSource;
    }

    public String getGpsRouteJson() {
        return gpsRouteJson;
    }

    public void setGpsRouteJson(String gpsRouteJson) {
        this.gpsRouteJson = gpsRouteJson;
    }
}
