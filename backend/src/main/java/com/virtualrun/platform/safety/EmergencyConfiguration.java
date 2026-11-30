package com.virtualrun.platform.safety;

import com.virtualrun.platform.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "emergency_configurations")
public class EmergencyConfiguration {

    @Id
    private Long id;

    @Column(name = "region_label", nullable = false, length = 120)
    private String regionLabel;

    @Column(name = "emergency_service_number", nullable = false, length = 30)
    private String emergencyServiceNumber;

    @Column(name = "ambulance_number", nullable = false, length = 30)
    private String ambulanceNumber;

    @Column(name = "availability_notice", nullable = false, length = 500)
    private String availabilityNotice;

    @Column(name = "first_aid_guidance", nullable = false, length = 2000)
    private String firstAidGuidance;

    @Column(name = "heat_exhaustion_signs", nullable = false, length = 1500)
    private String heatExhaustionSigns;

    @Column(name = "dehydration_signs", nullable = false, length = 1500)
    private String dehydrationSigns;

    @Column(name = "when_to_stop", nullable = false, length = 1500)
    private String whenToStop;

    @Column(name = "seek_help_guidance", nullable = false, length = 1500)
    private String seekHelpGuidance;

    @Column(name = "emergency_instructions", nullable = false, length = 1500)
    private String emergencyInstructions;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_id")
    private User updatedBy;

    @PrePersist
    @PreUpdate
    void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRegionLabel() {
        return regionLabel;
    }

    public void setRegionLabel(String regionLabel) {
        this.regionLabel = regionLabel;
    }

    public String getEmergencyServiceNumber() {
        return emergencyServiceNumber;
    }

    public void setEmergencyServiceNumber(String emergencyServiceNumber) {
        this.emergencyServiceNumber = emergencyServiceNumber;
    }

    public String getAmbulanceNumber() {
        return ambulanceNumber;
    }

    public void setAmbulanceNumber(String ambulanceNumber) {
        this.ambulanceNumber = ambulanceNumber;
    }

    public String getAvailabilityNotice() {
        return availabilityNotice;
    }

    public void setAvailabilityNotice(String availabilityNotice) {
        this.availabilityNotice = availabilityNotice;
    }

    public String getFirstAidGuidance() {
        return firstAidGuidance;
    }

    public void setFirstAidGuidance(String firstAidGuidance) {
        this.firstAidGuidance = firstAidGuidance;
    }

    public String getHeatExhaustionSigns() {
        return heatExhaustionSigns;
    }

    public void setHeatExhaustionSigns(String heatExhaustionSigns) {
        this.heatExhaustionSigns = heatExhaustionSigns;
    }

    public String getDehydrationSigns() {
        return dehydrationSigns;
    }

    public void setDehydrationSigns(String dehydrationSigns) {
        this.dehydrationSigns = dehydrationSigns;
    }

    public String getWhenToStop() {
        return whenToStop;
    }

    public void setWhenToStop(String whenToStop) {
        this.whenToStop = whenToStop;
    }

    public String getSeekHelpGuidance() {
        return seekHelpGuidance;
    }

    public void setSeekHelpGuidance(String seekHelpGuidance) {
        this.seekHelpGuidance = seekHelpGuidance;
    }

    public String getEmergencyInstructions() {
        return emergencyInstructions;
    }

    public void setEmergencyInstructions(String emergencyInstructions) {
        this.emergencyInstructions = emergencyInstructions;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public User getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
    }
}
