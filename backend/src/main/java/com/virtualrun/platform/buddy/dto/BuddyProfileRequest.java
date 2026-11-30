package com.virtualrun.platform.buddy.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record BuddyProfileRequest(
        @NotBlank(message = "Display name is required.")
        @Size(max = 120)
        String displayName,

        @Size(max = 500)
        String photoUrl,

        @NotBlank(message = "Public city or running area is required (do not enter home address).")
        @Size(max = 140)
        String cityArea,

        @NotBlank(message = "Preferred distance is required.")
        @Size(max = 80)
        String preferredDistance,

        @NotBlank(message = "Pace range label is required.")
        @Size(max = 60)
        String paceRangeLabel,

        @NotNull(message = "Minimum pace is required.")
        @DecimalMin("2.0") @DecimalMax("20.0")
        BigDecimal minPaceMinKm,

        @NotNull(message = "Maximum pace is required.")
        @DecimalMin("2.0") @DecimalMax("20.0")
        BigDecimal maxPaceMinKm,

        @NotBlank(message = "Experience level is required.")
        @Pattern(regexp = "BEGINNER|INTERMEDIATE|ADVANCED", message = "Experience must be BEGINNER, INTERMEDIATE, or ADVANCED.")
        String experienceLevel,

        @NotBlank(message = "Preferred time is required.")
        @Pattern(regexp = "MORNING|EVENING|FLEXIBLE", message = "Preferred time must be MORNING, EVENING, or FLEXIBLE.")
        String preferredTime,

        @NotBlank(message = "Preferred running days are required.")
        @Size(max = 100)
        String preferredDays,

        @Size(max = 500)
        String bio,

        boolean visible
) {
}
