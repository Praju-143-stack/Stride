package com.virtualrun.platform.submission.dto;

import com.virtualrun.platform.submission.RunFormatUtil;
import com.virtualrun.platform.submission.RunSubmission;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminSubmissionResponse(
        Long id,
        String participantName,
        String participantEmail,
        String eventTitle,
        String category,
        BigDecimal distanceKm,
        String duration,
        String pace,
        LocalDate runDate,
        String status,
        String proofUrl,
        String reviewNote,
        Integer estimatedSteps,
        String stepSource,
        Integer estimatedCalories,
        String trackingSource
) {
    public AdminSubmissionResponse(
            Long id,
            String participantName,
            String participantEmail,
            String eventTitle,
            String category,
            BigDecimal distanceKm,
            String duration,
            String pace,
            LocalDate runDate,
            String status,
            String proofUrl,
            String reviewNote
    ) {
        this(id, participantName, participantEmail, eventTitle, category, distanceKm,
                duration, pace, runDate, status, proofUrl, reviewNote,
                null, null, null, "SCREENSHOT_UPLOAD");
    }

    public static AdminSubmissionResponse from(RunSubmission submission) {
        String proofUrl = submission.getProofImagePath() != null && !submission.getProofImagePath().isBlank()
                ? "/api/files/proofs/" + submission.getProofImagePath()
                : null;
        return new AdminSubmissionResponse(
                submission.getId(),
                submission.getParticipant().getFullName(),
                submission.getParticipant().getEmail(),
                submission.getEvent().getEventName(),
                submission.getCategory(),
                submission.getDistance(),
                RunFormatUtil.formatDuration(submission.getDurationSeconds()),
                submission.getAveragePace() != null
                        ? submission.getAveragePace()
                        : RunFormatUtil.formatPace(submission.getDistance(), submission.getDurationSeconds()),
                submission.getRunningDate(),
                submission.getVerificationStatus().name(),
                proofUrl,
                submission.getReviewNote(),
                submission.getEstimatedSteps(),
                submission.getStepSource(),
                submission.getEstimatedCalories(),
                submission.getTrackingSource() != null ? submission.getTrackingSource() : "SCREENSHOT_UPLOAD"
        );
    }
}
