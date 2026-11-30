package com.virtualrun.platform.event.dto;

import com.virtualrun.platform.event.EventStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateEventStatusRequest(
        @NotNull(message = "Event status is required")
        EventStatus status
) {
}
