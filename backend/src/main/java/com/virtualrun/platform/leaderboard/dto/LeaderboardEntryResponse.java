package com.virtualrun.platform.leaderboard.dto;

import com.virtualrun.platform.submission.RunFormatUtil;
import com.virtualrun.platform.submission.RunSubmission;
import java.math.BigDecimal;
import java.time.LocalDate;

public record LeaderboardEntryResponse(
        int rank,
        String runnerName,
        String city,
        Long eventId,
        String eventTitle,
        String category,
        BigDecimal distanceKm,
        String duration,
        String pace,
        LocalDate verifiedDate
) {
    public static LeaderboardEntryResponse from(int rank, RunSubmission submission) {
        LocalDate verifiedDate = submission.getReviewedAt() != null
                ? submission.getReviewedAt().toLocalDate()
                : submission.getRunningDate();
        return new LeaderboardEntryResponse(
                rank,
                submission.getParticipant().getFullName(),
                submission.getParticipant().getCity(),
                submission.getEvent().getId(),
                submission.getEvent().getEventName(),
                submission.getCategory(),
                submission.getDistance(),
                RunFormatUtil.formatDuration(submission.getDurationSeconds()),
                RunFormatUtil.formatPace(submission.getDistance(), submission.getDurationSeconds()),
                verifiedDate
        );
    }
}
