package com.virtualrun.platform.safety.dto;

import com.virtualrun.platform.safety.EmergencyIncident;
import java.time.LocalDateTime;

/**
 * Sanitized incident summary for Admins. Deliberately excludes private GPS coordinates,
 * share tokens, and emergency contact phone numbers.
 */
public record AdminEmergencyIncidentResponse(
        Long id,
        Long participantId,
        String participantName,
        Long gpsRunId,
        String status,
        String actionType,
        boolean locationSharingActive,
        String notes,
        LocalDateTime requestedAt,
        LocalDateTime resolvedAt
) {
    public static AdminEmergencyIncidentResponse from(EmergencyIncident inc) {
        return new AdminEmergencyIncidentResponse(
                inc.getId(),
                inc.getParticipant().getId(),
                inc.getParticipant().getFullName(),
                inc.getGpsRun() != null ? inc.getGpsRun().getId() : null,
                inc.getStatus(),
                inc.getActionType(),
                inc.isLocationSharingActive(),
                inc.getNotes(),
                inc.getRequestedAt(),
                inc.getResolvedAt()
        );
    }
}
