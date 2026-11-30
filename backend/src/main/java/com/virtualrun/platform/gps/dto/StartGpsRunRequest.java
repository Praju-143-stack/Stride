package com.virtualrun.platform.gps.dto;

import jakarta.validation.constraints.Size;

public record StartGpsRunRequest(
        Long eventId,
        @Size(max = 30) String category
) {
}
