package com.virtualrun.platform.health;

import com.virtualrun.platform.health.HealthResponse.DatabaseHealth;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Performs live application and MySQL database connectivity verification.
 */
@Service
public class HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthService.class);

    private final JdbcTemplate jdbcTemplate;
    private final String serviceName;
    private final String appVersion;

    public HealthService(
            JdbcTemplate jdbcTemplate,
            @Value("${spring.application.name:virtual-run-platform}") String serviceName,
            @Value("${app.version:0.1.0-SNAPSHOT}") String appVersion
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.serviceName = serviceName;
        this.appVersion = appVersion;
    }

    public HealthResponse checkHealth() {
        long startNanos = System.nanoTime();
        try {
            String serverVersion = jdbcTemplate.queryForObject("SELECT VERSION()", String.class);
            String databaseName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);

            DatabaseHealth dbHealth = new DatabaseHealth(
                    "CONNECTED",
                    "MySQL",
                    databaseName,
                    serverVersion,
                    elapsedMs,
                    "Connection pool active and responding to queries."
            );

            return new HealthResponse(
                    "UP",
                    serviceName,
                    appVersion,
                    Instant.now(),
                    dbHealth
            );
        } catch (DataAccessException ex) {
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNanos) / 1_000_000L);
            log.warn("MySQL health check failed: {}", ex.getMessage());

            DatabaseHealth dbHealth = new DatabaseHealth(
                    "DISCONNECTED",
                    "MySQL",
                    null,
                    null,
                    elapsedMs,
                    "Unable to query MySQL database. Verify DB service and environment credentials."
            );

            return new HealthResponse(
                    "DEGRADED",
                    serviceName,
                    appVersion,
                    Instant.now(),
                    dbHealth
            );
        }
    }
}
