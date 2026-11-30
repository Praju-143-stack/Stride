package com.virtualrun.platform.safety.dto;

import com.virtualrun.platform.safety.EmergencyIncident;
import java.time.LocalDateTime;

public record EmergencyIncidentResponse(
        Long id,
        Long gpsRunId,
        String status,
        String actionType,
        Double sharedLatitude,
        Double sharedLongitude,
        Double locationAccuracyM,
        boolean locationSharingActive,
        String shareToken,
        String notes,
        LocalDateTime requestedAt,
        LocalDateTime resolvedAt
) {
    public static EmergencyIncidentResponse from(EmergencyIncident inc) {
        return new EmergencyIncidentResponse(
                inc.getId(),
                inc.getGpsRun() != null ? inc.getGpsRun().getId() : null,
                inc.getStatus(),
                inc.getActionType(),
                inc.getSharedLatitude(),
                inc.getSharedLongitude(),
                inc.getLocationAccuracyM(),
                inc.isLocationSharingActive(),
                inc.getShareToken(),
                inc.getNotes(),
                inc.getRequestedAt(),
                inc.getResolvedAt()
        );
    }
}
