package com.virtualrun.platform.user.dto;

public record AdminOverviewStatsResponse(
        long totalParticipants,
        long activeEvents,
        long completedEvents,
        long upcomingEvents,
        long totalSubmissions,
        long pendingVerifications,
        long approvedSubmissions,
        long rejectedSubmissions,
        long totalRegistrations,
        long certificatesGenerated
) {
}
