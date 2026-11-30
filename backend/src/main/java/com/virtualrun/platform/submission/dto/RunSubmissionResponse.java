package com.virtualrun.platform.submission.dto;

import com.virtualrun.platform.submission.RunFormatUtil;
import com.virtualrun.platform.submission.RunSubmission;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RunSubmissionResponse(
        Long id,
        Long eventId,
        String eventTitle,
        String category,
        BigDecimal distanceKm,
        String duration,
        Long durationSeconds,
        String pace,
        LocalDate runDate,
        String status,
        String certificateCode,
        String reviewNote,
        String proofUrl,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer estimatedSteps,
        String stepSource,
        Integer estimatedCalories,
        String trackingSource,
        String gpsRouteJson
) {
    public RunSubmissionResponse(
            Long id,
            Long eventId,
            String eventTitle,
            String category,
            BigDecimal distanceKm,
            String duration,
            Long durationSeconds,
            String pace,
            LocalDate runDate,
            String status,
            String certificateCode,
            String reviewNote,
            String proofUrl
    ) {
        this(id, eventId, eventTitle, category, distanceKm, duration, durationSeconds, pace,
                runDate, status, certificateCode, reviewNote, proofUrl,
                null, null, null, null, null, "SCREENSHOT_UPLOAD", null);
    }

    public static RunSubmissionResponse from(RunSubmission submission, String certificateCode) {
        String proofUrl = submission.getProofImagePath() != null && !submission.getProofImagePath().isBlank()
                ? "/api/files/proofs/" + submission.getProofImagePath()
                : null;
        return new RunSubmissionResponse(
                submission.getId(),
                submission.getEvent().getId(),
                submission.getEvent().getEventName(),
                submission.getCategory(),
                submission.getDistance(),
                RunFormatUtil.formatDuration(submission.getDurationSeconds()),
                submission.getDurationSeconds(),
                submission.getAveragePace() != null
                        ? submission.getAveragePace()
                        : RunFormatUtil.formatPace(submission.getDistance(), submission.getDurationSeconds()),
                submission.getRunningDate(),
                submission.getVerificationStatus().name(),
                certificateCode,
                submission.getReviewNote(),
                proofUrl,
                submission.getStartTime(),
                submission.getEndTime(),
                submission.getEstimatedSteps(),
                submission.getStepSource(),
                submission.getEstimatedCalories(),
                submission.getTrackingSource() != null ? submission.getTrackingSource() : "SCREENSHOT_UPLOAD",
                submission.getGpsRouteJson()
        );
    }
}
