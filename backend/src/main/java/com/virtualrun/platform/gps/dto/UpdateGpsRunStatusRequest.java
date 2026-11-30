package com.virtualrun.platform.gps.dto;

import com.virtualrun.platform.gps.GpsRunStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateGpsRunStatusRequest(
        @NotNull GpsRunStatus status,
        @Min(0) Long elapsedSeconds,
        @Min(0) Integer estimatedSteps,
        String stepSource
) {
}
