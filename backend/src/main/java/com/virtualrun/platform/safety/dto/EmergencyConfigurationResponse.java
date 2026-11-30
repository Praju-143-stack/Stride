package com.virtualrun.platform.safety.dto;

import com.virtualrun.platform.safety.EmergencyConfiguration;
import java.time.LocalDateTime;

public record EmergencyConfigurationResponse(
        Long id,
        String regionLabel,
        String emergencyServiceNumber,
        String ambulanceNumber,
        String availabilityNotice,
        String firstAidGuidance,
        String heatExhaustionSigns,
        String dehydrationSigns,
        String whenToStop,
        String seekHelpGuidance,
        String emergencyInstructions,
        LocalDateTime updatedAt
) {
    public static EmergencyConfigurationResponse from(EmergencyConfiguration cfg) {
        return new EmergencyConfigurationResponse(
                cfg.getId(),
                cfg.getRegionLabel(),
                cfg.getEmergencyServiceNumber(),
                cfg.getAmbulanceNumber(),
                cfg.getAvailabilityNotice(),
                cfg.getFirstAidGuidance(),
                cfg.getHeatExhaustionSigns(),
                cfg.getDehydrationSigns(),
                cfg.getWhenToStop(),
                cfg.getSeekHelpGuidance(),
                cfg.getEmergencyInstructions(),
                cfg.getUpdatedAt()
        );
    }
}
