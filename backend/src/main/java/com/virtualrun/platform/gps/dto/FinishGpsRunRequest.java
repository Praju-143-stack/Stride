package com.virtualrun.platform.gps.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

public record FinishGpsRunRequest(
        List<@Valid GpsPointDto> points,
        @Min(1) Long elapsedSeconds,
        @Min(0) Integer estimatedSteps,
        @Size(max = 30) String stepSource,
        @Min(0) Integer estimatedCalories,
        Long eventId,
        @Size(max = 30) String category,
        @Size(max = 300) String notes,
        Boolean submitToEvent
) {
}
