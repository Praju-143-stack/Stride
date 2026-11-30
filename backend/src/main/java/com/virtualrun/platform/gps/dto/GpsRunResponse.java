package com.virtualrun.platform.gps.dto;

import com.virtualrun.platform.gps.GpsRun;
import com.virtualrun.platform.submission.RunFormatUtil;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record GpsRunResponse(
        Long id,
        Long eventId,
        String eventTitle,
        String category,
        String status,
        String trackingSource,
        LocalDate runDate,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Long totalDurationSeconds,
        String durationFormatted,
        BigDecimal distanceKm,
        String averagePace,
        Integer estimatedSteps,
        String stepSource,
        Integer estimatedCalories,
        String routePointsJson,
        Long submissionId,
        String submissionStatus,
        String emergencyStatus,
        LocalDateTime emergencyUpdatedAt
) {
    public static GpsRunResponse from(GpsRun run) {
        return new GpsRunResponse(
                run.getId(),
                run.getEvent() != null ? run.getEvent().getId() : null,
                run.getEvent() != null ? run.getEvent().getEventName() : null,
                run.getCategory(),
                run.getStatus().name(),
                run.getTrackingSource(),
                run.getRunDate(),
                run.getStartTime(),
                run.getEndTime(),
                run.getTotalDurationSeconds(),
                RunFormatUtil.formatDuration(run.getTotalDurationSeconds()),
                run.getDistanceKm(),
                run.getAveragePace() != null
                        ? run.getAveragePace()
                        : RunFormatUtil.formatPace(run.getDistanceKm(), run.getTotalDurationSeconds()),
                run.getEstimatedSteps(),
                run.getStepSource(),
                run.getEstimatedCalories(),
                run.getRoutePointsJson(),
                run.getSubmission() != null ? run.getSubmission().getId() : null,
                run.getSubmission() != null ? run.getSubmission().getVerificationStatus().name() : null,
                run.getEmergencyStatus() != null ? run.getEmergencyStatus() : "NORMAL",
                run.getEmergencyUpdatedAt()
        );
    }
}
