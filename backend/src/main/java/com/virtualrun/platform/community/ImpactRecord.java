package com.virtualrun.platform.community;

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
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "impact_records")
public class ImpactRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private CommunityActivity activity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "participant_id")
    private User participant;

    @Column(name = "trees_planted", nullable = false)
    private Integer treesPlanted = 0;

    @Column(name = "waste_collected_kg", nullable = false, precision = 8, scale = 2)
    private BigDecimal wasteCollectedKg = BigDecimal.ZERO;

    @Column(name = "volunteer_hours", nullable = false, precision = 5, scale = 2)
    private BigDecimal volunteerHours = BigDecimal.ZERO;

    @Column(length = 500)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by_id", nullable = false)
    private User recordedBy;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    @PrePersist
    protected void onCreate() {
        if (this.recordedAt == null) this.recordedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public CommunityActivity getActivity() { return activity; }
    public void setActivity(CommunityActivity activity) { this.activity = activity; }
    public User getParticipant() { return participant; }
    public void setParticipant(User participant) { this.participant = participant; }
    public Integer getTreesPlanted() { return treesPlanted; }
    public void setTreesPlanted(Integer treesPlanted) { this.treesPlanted = treesPlanted; }
    public BigDecimal getWasteCollectedKg() { return wasteCollectedKg; }
    public void setWasteCollectedKg(BigDecimal wasteCollectedKg) { this.wasteCollectedKg = wasteCollectedKg; }
    public BigDecimal getVolunteerHours() { return volunteerHours; }
    public void setVolunteerHours(BigDecimal volunteerHours) { this.volunteerHours = volunteerHours; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public User getRecordedBy() { return recordedBy; }
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
}
