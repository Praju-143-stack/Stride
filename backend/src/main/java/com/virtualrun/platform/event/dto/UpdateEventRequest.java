package com.virtualrun.platform.event.dto;

import com.virtualrun.platform.event.EventStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record UpdateEventRequest(
        @NotBlank(message = "Event title is required")
        @Size(min = 3, max = 160, message = "Event title must be between 3 and 160 characters")
        String title,

        @Size(max = 160)
        String subtitle,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
        String description,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotEmpty(message = "At least one distance category is required")
        List<@NotBlank String> distances,

        EventStatus status
) {
}
