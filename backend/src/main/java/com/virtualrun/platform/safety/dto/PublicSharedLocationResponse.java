package com.virtualrun.platform.safety.dto;

import com.virtualrun.platform.safety.EmergencyIncident;
import java.time.LocalDateTime;

public record PublicSharedLocationResponse(
        String runnerName,
        String status,
        Double latitude,
        Double longitude,
        Double accuracyMeters,
        boolean locationSharingActive,
        LocalDateTime requestedAt,
        String notes
) {
    public static PublicSharedLocationResponse from(EmergencyIncident inc) {
        return new PublicSharedLocationResponse(
                inc.getParticipant().getFullName(),
                inc.getStatus(),
                inc.getSharedLatitude(),
                inc.getSharedLongitude(),
                inc.getLocationAccuracyM(),
                inc.isLocationSharingActive(),
                inc.getRequestedAt(),
                inc.getNotes()
        );
    }
}
