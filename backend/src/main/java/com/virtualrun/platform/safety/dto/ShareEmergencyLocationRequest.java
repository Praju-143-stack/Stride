package com.virtualrun.platform.safety.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShareEmergencyLocationRequest(
        Long gpsRunId,

        @NotBlank(message = "Action type is required.")
        @Pattern(
                regexp = "SHARE_LOCATION|CALL_EMERGENCY|CALL_AMBULANCE|CONTACT_ICE|REQUEST_ASSISTANCE",
                message = "Unsupported emergency action type."
        )
        String actionType,

        boolean consentToShareLocation,

        @DecimalMin("-90.0") @DecimalMax("90.0")
        Double latitude,

        @DecimalMin("-180.0") @DecimalMax("180.0")
        Double longitude,

        Double accuracyMeters,

        @Size(max = 500)
        String notes
) {
}
