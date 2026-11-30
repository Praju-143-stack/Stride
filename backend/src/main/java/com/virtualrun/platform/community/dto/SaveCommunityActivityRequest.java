package com.virtualrun.platform.community.dto;

import com.virtualrun.platform.community.ActivityStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record SaveCommunityActivityRequest(
        @NotNull(message = "Activity category is required")
        Long categoryId,

        @NotBlank(message = "Activity title is required")
        @Size(min = 3, max = 160)
        String title,

        @NotBlank(message = "Activity description is required")
        @Size(min = 10, max = 2000)
        String description,

        @NotNull(message = "Activity date is required")
        LocalDate activityDate,

        @NotBlank(message = "Start time is required")
        @Size(max = 20)
        String startTime,

        @NotBlank(message = "Location is required")
        @Size(max = 200)
        String location,

        @Size(max = 150)
        String waterBodyName,

        @Size(max = 250)
        String meetingPoint,

        @Size(max = 1500)
        String safetyInstructions,

        @NotBlank(message = "Organizer name is required")
        @Size(max = 120)
        String organizerName,

        @NotBlank(message = "Organizer contact is required")
        @Size(max = 160)
        String organizerContact,

        @NotNull(message = "Maximum capacity is required")
        @Min(value = 1, message = "Maximum capacity must be at least 1")
        Integer maxCapacity,

        Double latitude,
        Double longitude,
        ActivityStatus status,
        Boolean featured
) {
}
