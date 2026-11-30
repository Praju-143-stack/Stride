package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.UserReport;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record AdminReportResponse(
        Long id,
        Long reporterId,
        String reporterName,
        Long reportedUserId,
        String reportedUserName,
        String reportedUserEmail,
        boolean reportedUserRestricted,
        String reason,
        String details,
        String status,
        String adminNote,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt,
        String reviewedByName
) {
    public static AdminReportResponse from(UserReport report) {
        return new AdminReportResponse(
                report.getId(),
                report.getReporter().getId(),
                report.getReporter().getFullName(),
                report.getReportedUser().getId(),
                report.getReportedUser().getFullName(),
                report.getReportedUser().getEmail(),
                report.getReportedUser().isRestricted(),
                report.getReason(),
                report.getDetails(),
                report.getStatus(),
                report.getAdminNote(),
                report.getCreatedAt(),
                report.getReviewedAt(),
                report.getReviewedBy() != null ? report.getReviewedBy().getFullName() : null
        );
    }

    public record ReviewReportRequest(
            @NotBlank(message = "Review status is required.")
            @Pattern(regexp = "REVIEWED|ACTION_TAKEN|DISMISSED")
            String status,

            @Size(max = 500)
            String adminNote,

            Boolean restrictReportedUser
    ) {
    }
}
