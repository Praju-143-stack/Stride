package com.virtualrun.platform.registration.dto;

import com.virtualrun.platform.registration.EventRegistration;
import java.time.LocalDate;

public record AdminRegistrationResponse(
        Long registrationId,
        Long eventId,
        String eventTitle,
        Long participantId,
        String participantName,
        String participantEmail,
        String city,
        String selectedDistance,
        LocalDate registeredAt,
        String eventWindow,
        String eventStatus
) {
    public static AdminRegistrationResponse from(EventRegistration reg) {
        String window = reg.getEvent().getStartDate() + " – " + reg.getEvent().getEndDate();
        return new AdminRegistrationResponse(
                reg.getId(),
                reg.getEvent().getId(),
                reg.getEvent().getEventName(),
                reg.getParticipant().getId(),
                reg.getParticipant().getFullName(),
                reg.getParticipant().getEmail(),
                reg.getParticipant().getCity(),
                reg.getSelectedDistance(),
                reg.getRegistrationDate().toLocalDate(),
                window,
                reg.getEvent().getStatus().name()
        );
    }
}
