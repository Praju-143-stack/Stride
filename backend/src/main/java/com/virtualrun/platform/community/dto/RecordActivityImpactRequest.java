package com.virtualrun.platform.community.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record RecordActivityImpactRequest(
        @Min(0) Integer treesPlanted,
        @DecimalMin("0.00") BigDecimal wasteCollectedKg,
        @DecimalMin("0.00") BigDecimal volunteerHours,
        @Size(max = 500) String notes,
        Boolean markCompleted
) {
}
