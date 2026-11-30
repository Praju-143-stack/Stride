package com.virtualrun.platform.community.dto;

import com.virtualrun.platform.community.VolunteerRegistration;
import java.time.LocalDate;

public record VolunteerRegistrationResponse(
        Long registrationId,
        Long activityId,
        String activityTitle,
        String categoryCode,
        String categoryName,
        LocalDate activityDate,
        String startTime,
        String location,
        String activityStatus,
        Long participantId,
        String participantName,
        String participantEmail,
        String status,
        Integer verifiedTreesPlanted,
        boolean verifiedCleanupCompleted,
        String impactNotes,
        LocalDate registeredAt
) {
    public static VolunteerRegistrationResponse from(VolunteerRegistration reg) {
        return new VolunteerRegistrationResponse(
                reg.getId(),
                reg.getActivity().getId(),
                reg.getActivity().getTitle(),
                reg.getActivity().getCategory().getCode(),
                reg.getActivity().getCategory().getName(),
                reg.getActivity().getActivityDate(),
                reg.getActivity().getStartTime(),
                reg.getActivity().getLocation(),
                reg.getActivity().getStatus().name(),
                reg.getParticipant().getId(),
                reg.getParticipant().getFullName(),
                reg.getParticipant().getEmail(),
                reg.getStatus().name(),
                reg.getVerifiedTreesPlanted(),
                reg.isVerifiedCleanupCompleted(),
                reg.getImpactNotes(),
                reg.getRegisteredAt().toLocalDate()
        );
    }
}
