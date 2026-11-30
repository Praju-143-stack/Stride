package com.virtualrun.platform.community;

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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "volunteer_registrations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_volunteer_activity_participant",
                columnNames = {"activity_id", "participant_id"}
        )
)
public class VolunteerRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private CommunityActivity activity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private User participant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VolunteerRegistrationStatus status = VolunteerRegistrationStatus.REGISTERED;

    @Column(name = "verified_trees_planted", nullable = false)
    private Integer verifiedTreesPlanted = 0;

    @Column(name = "verified_cleanup_completed", nullable = false)
    private boolean verifiedCleanupCompleted = false;

    @Column(name = "impact_notes", length = 500)
    private String impactNotes;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private LocalDateTime registeredAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by_id")
    private User verifiedBy;

    @PrePersist
    protected void onCreate() {
        if (this.registeredAt == null) this.registeredAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public CommunityActivity getActivity() { return activity; }
    public void setActivity(CommunityActivity activity) { this.activity = activity; }
    public User getParticipant() { return participant; }
    public void setParticipant(User participant) { this.participant = participant; }
    public VolunteerRegistrationStatus getStatus() { return status; }
    public void setStatus(VolunteerRegistrationStatus status) { this.status = status; }
    public Integer getVerifiedTreesPlanted() { return verifiedTreesPlanted; }
    public void setVerifiedTreesPlanted(Integer verifiedTreesPlanted) { this.verifiedTreesPlanted = verifiedTreesPlanted; }
    public boolean isVerifiedCleanupCompleted() { return verifiedCleanupCompleted; }
    public void setVerifiedCleanupCompleted(boolean verifiedCleanupCompleted) { this.verifiedCleanupCompleted = verifiedCleanupCompleted; }
    public String getImpactNotes() { return impactNotes; }
    public void setImpactNotes(String impactNotes) { this.impactNotes = impactNotes; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }
}
