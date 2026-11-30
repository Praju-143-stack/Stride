package com.virtualrun.platform.gps.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateEmergencyStatusRequest(
        @NotBlank(message = "Emergency status is required.")
        @Pattern(
                regexp = "NORMAL|ASSISTANCE_REQUESTED|EMERGENCY_RESOLVED",
                message = "Emergency status must be NORMAL, ASSISTANCE_REQUESTED, or EMERGENCY_RESOLVED."
        )
        String emergencyStatus
) {
}
