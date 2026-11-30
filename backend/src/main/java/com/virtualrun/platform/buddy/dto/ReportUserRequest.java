package com.virtualrun.platform.buddy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ReportUserRequest(
        @NotNull(message = "Reported user ID is required.")
        Long reportedUserId,

        @NotBlank(message = "Report reason is required.")
        @Pattern(
                regexp = "HARASSMENT|SPAM|UNSAFE_BEHAVIOR|INAPPROPRIATE_PROFILE|OTHER",
                message = "Invalid report reason."
        )
        String reason,

        @NotBlank(message = "Please provide brief details about the safety issue.")
        @Size(max = 1000)
        String details
) {
}
