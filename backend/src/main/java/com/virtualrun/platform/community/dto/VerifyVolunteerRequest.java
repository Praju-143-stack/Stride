package com.virtualrun.platform.community.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyVolunteerRequest(
        @NotNull Boolean attended,
        @Min(0) Integer verifiedTreesPlanted,
        Boolean verifiedCleanupCompleted,
        @Size(max = 500) String impactNotes
) {
}
