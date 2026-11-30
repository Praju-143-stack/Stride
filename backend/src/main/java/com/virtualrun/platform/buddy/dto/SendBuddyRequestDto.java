package com.virtualrun.platform.buddy.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendBuddyRequestDto(
        @NotNull(message = "Target runner ID is required.")
        Long receiverUserId,

        @Size(max = 300)
        String message
) {
}
