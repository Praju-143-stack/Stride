package com.virtualrun.platform.registration.dto;

import com.virtualrun.platform.registration.EventRegistration;
import java.time.LocalDate;

public record RegistrationResponse(
        Long registrationId,
        Long eventId,
        String eventTitle,
        String selectedDistance,
        LocalDate registeredAt,
        String eventWindow
) {
    public static RegistrationResponse from(EventRegistration reg) {
        String window = reg.getEvent().getStartDate() + " – " + reg.getEvent().getEndDate();
        return new RegistrationResponse(
                reg.getId(),
                reg.getEvent().getId(),
                reg.getEvent().getEventName(),
                reg.getSelectedDistance(),
                reg.getRegistrationDate().toLocalDate(),
                window
        );
    }
}
