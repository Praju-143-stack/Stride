package com.virtualrun.platform.community.dto;

import java.util.List;

public record ParticipantCommunitySummaryResponse(
        long activitiesJoined,
        long upcomingActivities,
        long completedActivities,
        long verifiedTreesPlanted,
        long verifiedCleanupsCompleted,
        List<VolunteerRegistrationResponse> registrations
) {
}
