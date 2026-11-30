package com.virtualrun.platform.registration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRegistrationRequest(
        @NotNull(message = "Event ID is required")
        Long eventId,

        @NotBlank(message = "Selected distance is required")
        @Size(max = 30)
        String selectedDistance
) {
}
