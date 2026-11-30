package com.virtualrun.platform.health;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/**
 * Structured health diagnostic payload returned by {@code GET /api/health}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HealthResponse(
        String status,
        String service,
        String version,
        Instant timestamp,
        DatabaseHealth database
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DatabaseHealth(
            String status,
            String engine,
            String databaseName,
            String serverVersion,
            long responseTimeMs,
            String detail
    ) {
    }
}
