package com.virtualrun.platform.buddy.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CreateGroupRunRequest(
        @NotBlank(message = "Group run title is required.")
        @Size(max = 160)
        String title,

        @Size(max = 1000)
        String description,

        @NotNull(message = "Run date is required.")
        LocalDate runDate,

        @NotBlank(message = "Start time is required.")
        @Size(max = 20)
        String startTime,

        @NotBlank(message = "Public meeting point is required (e.g., park gate or track).")
        @Size(max = 250)
        String meetingPoint,

        @NotBlank(message = "City/area is required.")
        @Size(max = 140)
        String cityArea,

        @NotBlank(message = "Target distance is required.")
        @Size(max = 30)
        String targetDistance,

        @NotBlank(message = "Expected pace is required.")
        @Size(max = 50)
        String expectedPace,

        @Min(2) @Max(100)
        int maxMembers,

        @NotBlank(message = "Visibility is required.")
        @Pattern(regexp = "PUBLIC|PRIVATE")
        String visibility,

        @Size(max = 500)
        String plannedRouteSummary
) {
}
