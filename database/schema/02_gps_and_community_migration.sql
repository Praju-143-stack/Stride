-- =============================================================================
-- StridePulse Migration: GPS Run Tracking, Step Counter & Community Impact
-- Safe additive migration (no DROP TABLE or data deletion)
-- =============================================================================

USE stridepulse;

-- Extend run_submissions with optional GPS & step-counter telemetry (MySQL 8.0 compatible)
ALTER TABLE run_submissions
    MODIFY COLUMN proof_image_path VARCHAR(500) NULL;

SET @col_exists := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'run_submissions' AND COLUMN_NAME = 'start_time'
);
SET @sql := IF(@col_exists = 0,
    'ALTER TABLE run_submissions
        ADD COLUMN start_time DATETIME(6) NULL,
        ADD COLUMN end_time DATETIME(6) NULL,
        ADD COLUMN average_pace VARCHAR(32) NULL,
        ADD COLUMN estimated_steps INT NULL,
        ADD COLUMN step_source VARCHAR(30) NULL,
        ADD COLUMN estimated_calories INT NULL,
        ADD COLUMN tracking_source VARCHAR(30) NOT NULL DEFAULT ''SCREENSHOT_UPLOAD'',
        ADD COLUMN gps_route_json LONGTEXT NULL',
    'SELECT ''run_submissions telemetry columns already exist'' AS migration_info'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS gps_runs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    event_id BIGINT NULL,
    category VARCHAR(30) NULL,
    status VARCHAR(20) NOT NULL,
    tracking_source VARCHAR(30) NOT NULL,
    run_date DATE NOT NULL,
    start_time DATETIME(6) NOT NULL,
    end_time DATETIME(6) NULL,
    total_duration_seconds BIGINT NOT NULL DEFAULT 0,
    distance_km DECIMAL(7, 2) NOT NULL DEFAULT 0.00,
    average_pace VARCHAR(32) NULL,
    estimated_steps INT NOT NULL DEFAULT 0,
    step_source VARCHAR(30) NOT NULL DEFAULT 'UNAVAILABLE',
    estimated_calories INT NOT NULL DEFAULT 0,
    route_points_json LONGTEXT NULL,
    submission_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_gps_runs_participant (participant_id, created_at),
    CONSTRAINT fk_gps_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_gps_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE SET NULL,
    CONSTRAINT fk_gps_submission FOREIGN KEY (submission_id) REFERENCES run_submissions (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS activity_categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(300) NULL,
    display_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_activity_category_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS community_activities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    activity_date DATE NOT NULL,
    start_time VARCHAR(20) NOT NULL,
    location VARCHAR(200) NOT NULL,
    water_body_name VARCHAR(150) NULL,
    meeting_point VARCHAR(250) NULL,
    safety_instructions VARCHAR(1500) NULL,
    organizer_name VARCHAR(120) NOT NULL,
    organizer_contact VARCHAR(160) NOT NULL,
    image_path VARCHAR(500) NULL,
    max_capacity INT NOT NULL,
    latitude DOUBLE NULL,
    longitude DOUBLE NULL,
    status VARCHAR(20) NOT NULL,
    featured BIT(1) NOT NULL DEFAULT 0,
    total_trees_planted INT NOT NULL DEFAULT 0,
    total_waste_collected_kg DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    cleanup_summary VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_community_status_date (status, activity_date),
    INDEX idx_community_category (category_id),
    CONSTRAINT fk_comm_category FOREIGN KEY (category_id) REFERENCES activity_categories (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS volunteer_registrations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    participant_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    verified_trees_planted INT NOT NULL DEFAULT 0,
    verified_cleanup_completed BIT(1) NOT NULL DEFAULT 0,
    impact_notes VARCHAR(500) NULL,
    registered_at DATETIME(6) NOT NULL,
    cancelled_at DATETIME(6) NULL,
    verified_at DATETIME(6) NULL,
    verified_by_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_volunteer_activity_participant UNIQUE (activity_id, participant_id),
    INDEX idx_vol_participant (participant_id),
    CONSTRAINT fk_vol_activity FOREIGN KEY (activity_id) REFERENCES community_activities (id) ON DELETE CASCADE,
    CONSTRAINT fk_vol_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_vol_verifier FOREIGN KEY (verified_by_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS impact_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    participant_id BIGINT NULL,
    trees_planted INT NOT NULL DEFAULT 0,
    waste_collected_kg DECIMAL(8, 2) NOT NULL DEFAULT 0.00,
    volunteer_hours DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    notes VARCHAR(500) NULL,
    recorded_by_id BIGINT NOT NULL,
    recorded_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_impact_activity (activity_id),
    CONSTRAINT fk_impact_activity FOREIGN KEY (activity_id) REFERENCES community_activities (id) ON DELETE CASCADE,
    CONSTRAINT fk_impact_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_impact_recorder FOREIGN KEY (recorded_by_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
