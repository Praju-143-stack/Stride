-- =============================================================================
-- StridePulse RunSafe Migration:
--   - User moderation flag (restricted)
--   - GPS Run emergency status tracking
--   - Emergency Contacts, Configuration & Incident logs
--   - Run With Me Buddy profiles, requests, connections, blocks, reports, groups, invitations
-- Safe additive MySQL 8.0+ migration (no table drops or data deletion)
-- =============================================================================

USE stridepulse;

-- 1. Add restricted flag to users
SET @u_col := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'restricted'
);
SET @u_sql := IF(@u_col = 0,
    'ALTER TABLE users ADD COLUMN restricted BIT(1) NOT NULL DEFAULT 0',
    'SELECT ''users.restricted exists'' AS info'
);
PREPARE stmt FROM @u_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. Add emergency status columns to gps_runs
SET @g_col := (
    SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'gps_runs' AND COLUMN_NAME = 'emergency_status'
);
SET @g_sql := IF(@g_col = 0,
    'ALTER TABLE gps_runs ADD COLUMN emergency_status VARCHAR(30) NOT NULL DEFAULT ''NORMAL'', ADD COLUMN emergency_updated_at DATETIME(6) NULL',
    'SELECT ''gps_runs.emergency_status exists'' AS info'
);
PREPARE stmt FROM @g_sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. Emergency Contacts (private to account owner)
CREATE TABLE IF NOT EXISTS emergency_contacts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    contact_name VARCHAR(120) NOT NULL,
    relationship VARCHAR(60) NOT NULL,
    phone_number VARCHAR(30) NOT NULL,
    is_primary BIT(1) NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_ice_participant (participant_id),
    CONSTRAINT fk_ice_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Emergency & Medical Support Configuration (managed by ADMIN)
CREATE TABLE IF NOT EXISTS emergency_configurations (
    id BIGINT NOT NULL,
    region_label VARCHAR(120) NOT NULL,
    emergency_service_number VARCHAR(30) NOT NULL,
    ambulance_number VARCHAR(30) NOT NULL,
    availability_notice VARCHAR(500) NOT NULL,
    first_aid_guidance VARCHAR(2000) NOT NULL,
    heat_exhaustion_signs VARCHAR(1500) NOT NULL,
    dehydration_signs VARCHAR(1500) NOT NULL,
    when_to_stop VARCHAR(1500) NOT NULL,
    seek_help_guidance VARCHAR(1500) NOT NULL,
    emergency_instructions VARCHAR(1500) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    updated_by_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_emcfg_updater FOREIGN KEY (updated_by_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Emergency Incidents (explicit user consent & status log)
CREATE TABLE IF NOT EXISTS emergency_incidents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    gps_run_id BIGINT NULL,
    status VARCHAR(30) NOT NULL,
    action_type VARCHAR(40) NOT NULL,
    shared_latitude DOUBLE NULL,
    shared_longitude DOUBLE NULL,
    location_accuracy_m DOUBLE NULL,
    location_sharing_active BIT(1) NOT NULL DEFAULT 0,
    share_token VARCHAR(64) NULL,
    notes VARCHAR(500) NULL,
    requested_at DATETIME(6) NOT NULL,
    resolved_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_incident_share_token UNIQUE (share_token),
    INDEX idx_incident_participant (participant_id, requested_at),
    CONSTRAINT fk_inc_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_inc_gps_run FOREIGN KEY (gps_run_id) REFERENCES gps_runs (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Buddy Profiles (no home addresses or precise GPS coordinates)
CREATE TABLE IF NOT EXISTS buddy_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    photo_url VARCHAR(500) NULL,
    city_area VARCHAR(140) NOT NULL,
    preferred_distance VARCHAR(80) NOT NULL,
    pace_range_label VARCHAR(60) NOT NULL,
    min_pace_min_km DECIMAL(4, 2) NOT NULL,
    max_pace_min_km DECIMAL(4, 2) NOT NULL,
    experience_level VARCHAR(30) NOT NULL,
    preferred_time VARCHAR(30) NOT NULL,
    preferred_days VARCHAR(100) NOT NULL,
    bio VARCHAR(500) NULL,
    visible BIT(1) NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_buddy_profile_user UNIQUE (user_id),
    INDEX idx_buddy_city_vis (visible, city_area),
    CONSTRAINT fk_bp_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Buddy Requests & Connections
CREATE TABLE IF NOT EXISTS buddy_requests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(300) NULL,
    created_at DATETIME(6) NOT NULL,
    responded_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    INDEX idx_br_receiver_status (receiver_id, status),
    INDEX idx_br_sender_status (sender_id, status),
    CONSTRAINT fk_br_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_br_receiver FOREIGN KEY (receiver_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS buddy_connections (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_a_id BIGINT NOT NULL,
    user_b_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_buddy_pair UNIQUE (user_a_id, user_b_id),
    CONSTRAINT fk_bc_user_a FOREIGN KEY (user_a_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_bc_user_b FOREIGN KEY (user_b_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. User Blocks & Safety Reports
CREATE TABLE IF NOT EXISTS user_blocks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    blocker_id BIGINT NOT NULL,
    blocked_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_block_pair UNIQUE (blocker_id, blocked_id),
    CONSTRAINT fk_ub_blocker FOREIGN KEY (blocker_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ub_blocked FOREIGN KEY (blocked_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_reports (
    id BIGINT NOT NULL AUTO_INCREMENT,
    reporter_id BIGINT NOT NULL,
    reported_user_id BIGINT NOT NULL,
    reason VARCHAR(80) NOT NULL,
    details VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    admin_note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    reviewed_at DATETIME(6) NULL,
    reviewed_by_id BIGINT NULL,
    PRIMARY KEY (id),
    INDEX idx_ur_status (status),
    CONSTRAINT fk_ur_reporter FOREIGN KEY (reporter_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_reported FOREIGN KEY (reported_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_reviewer FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Group Runs, Members & Run Invitations
CREATE TABLE IF NOT EXISTS group_runs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    creator_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(1000) NULL,
    run_date DATE NOT NULL,
    start_time VARCHAR(20) NOT NULL,
    meeting_point VARCHAR(250) NOT NULL,
    city_area VARCHAR(140) NOT NULL,
    target_distance VARCHAR(30) NOT NULL,
    expected_pace VARCHAR(50) NOT NULL,
    max_members INT NOT NULL,
    visibility VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    planned_route_summary VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_gr_status_date (status, run_date),
    CONSTRAINT fk_gr_creator FOREIGN KEY (creator_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS group_run_members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    group_run_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    live_location_consent BIT(1) NOT NULL DEFAULT 0,
    last_lat DOUBLE NULL,
    last_lng DOUBLE NULL,
    last_location_at DATETIME(6) NULL,
    joined_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_group_member UNIQUE (group_run_id, user_id),
    CONSTRAINT fk_gm_group FOREIGN KEY (group_run_id) REFERENCES group_runs (id) ON DELETE CASCADE,
    CONSTRAINT fk_gm_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS run_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    group_run_id BIGINT NULL,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    run_title VARCHAR(160) NOT NULL,
    run_date DATE NOT NULL,
    start_time VARCHAR(20) NOT NULL,
    meeting_point VARCHAR(250) NOT NULL,
    target_distance VARCHAR(30) NOT NULL,
    expected_pace VARCHAR(50) NOT NULL,
    visibility VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    responded_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    INDEX idx_ri_receiver_status (receiver_id, status),
    CONSTRAINT fk_ri_group FOREIGN KEY (group_run_id) REFERENCES group_runs (id) ON DELETE SET NULL,
    CONSTRAINT fk_ri_sender FOREIGN KEY (sender_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ri_receiver FOREIGN KEY (receiver_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
