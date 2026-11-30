package com.virtualrun.platform.safety.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmergencyConfigurationRequest(
        @NotBlank(message = "Region label is required.")
        @Size(max = 120)
        String regionLabel,

        @NotBlank(message = "Emergency service number is required.")
        @Size(max = 30)
        String emergencyServiceNumber,

        @NotBlank(message = "Ambulance number is required.")
        @Size(max = 30)
        String ambulanceNumber,

        @NotBlank(message = "Availability notice is required.")
        @Size(max = 500)
        String availabilityNotice,

        @NotBlank(message = "First aid guidance is required.")
        @Size(max = 2000)
        String firstAidGuidance,

        @NotBlank(message = "Heat exhaustion signs are required.")
        @Size(max = 1500)
        String heatExhaustionSigns,

        @NotBlank(message = "Dehydration signs are required.")
        @Size(max = 1500)
        String dehydrationSigns,

        @NotBlank(message = "When-to-stop guidance is required.")
        @Size(max = 1500)
        String whenToStop,

        @NotBlank(message = "Seek-help guidance is required.")
        @Size(max = 1500)
        String seekHelpGuidance,

        @NotBlank(message = "Emergency instructions are required.")
        @Size(max = 1500)
        String emergencyInstructions
) {
}
