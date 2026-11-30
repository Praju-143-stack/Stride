package com.virtualrun.platform.gps.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;

public record TrackGpsRunRequest(
        List<@Valid GpsPointDto> points,
        @Min(0) Long elapsedSeconds,
        @Min(0) Integer estimatedSteps,
        String stepSource
) {
}
