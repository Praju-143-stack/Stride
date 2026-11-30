package com.virtualrun.platform.submission.dto;

import com.virtualrun.platform.submission.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewSubmissionRequest(
        @NotNull(message = "Verification decision is required")
        VerificationStatus decision,

        @Size(max = 500, message = "Review note cannot exceed 500 characters")
        String note
) {
}
