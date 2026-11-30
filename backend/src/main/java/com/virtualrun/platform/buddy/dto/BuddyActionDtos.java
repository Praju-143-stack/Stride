package com.virtualrun.platform.buddy.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class BuddyActionDtos {

    public record UpdateGroupLocationRequest(
            boolean consentToShare,
            @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude
    ) {}

    public record UpdateGroupStatusRequest(
            @NotBlank @Pattern(regexp = "UPCOMING|ACTIVE|COMPLETED|CANCELLED")
            String status
    ) {}

    public record SendRunInvitationRequest(
            @NotNull(message = "Receiver buddy ID is required.")
            Long receiverUserId,
            Long groupRunId,
            @NotBlank(message = "Run title is required.") @Size(max = 160)
            String runTitle,
            @NotNull(message = "Run date is required.")
            LocalDate runDate,
            @NotBlank(message = "Start time is required.") @Size(max = 20)
            String startTime,
            @NotBlank(message = "Meeting point is required.") @Size(max = 250)
            String meetingPoint,
            @NotBlank(message = "Target distance is required.") @Size(max = 30)
            String targetDistance,
            @NotBlank(message = "Expected pace is required.") @Size(max = 50)
            String expectedPace,
            @Pattern(regexp = "PUBLIC|PRIVATE")
            String visibility
    ) {}
}
