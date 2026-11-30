package com.virtualrun.platform.community.dto;

import com.virtualrun.platform.community.ActivityStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateActivityStatusRequest(@NotNull ActivityStatus status) {
}
