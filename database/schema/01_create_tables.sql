-- =============================================================================
-- Virtual Run Management & Participant Tracking System
-- Phase 3: Core Application Tables Schema (MySQL 8.0+)
-- =============================================================================

USE stridepulse;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    city VARCHAR(100) NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    registration_date DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_name VARCHAR(160) NOT NULL,
    subtitle VARCHAR(160) NULL,
    description VARCHAR(2000) NOT NULL,
    target_distance VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_events_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS event_registrations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    selected_distance VARCHAR(30) NOT NULL,
    registration_date DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_registration_participant_event UNIQUE (participant_id, event_id),
    CONSTRAINT fk_reg_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS run_submissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    category VARCHAR(30) NOT NULL,
    distance DECIMAL(7, 2) NOT NULL,
    duration_seconds BIGINT NOT NULL,
    running_date DATE NOT NULL,
    proof_image_path VARCHAR(500) NOT NULL,
    notes VARCHAR(300) NULL,
    verification_status VARCHAR(20) NOT NULL,
    review_note VARCHAR(500) NULL,
    reviewed_by_id BIGINT NULL,
    reviewed_at DATETIME(6) NULL,
    submitted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_submissions_status (verification_status),
    INDEX idx_submissions_event_cat_status (event_id, category, verification_status),
    CONSTRAINT fk_sub_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_sub_reviewer FOREIGN KEY (reviewed_by_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificates (
    id BIGINT NOT NULL AUTO_INCREMENT,
    participant_id BIGINT NOT NULL,
    event_id BIGINT NOT NULL,
    submission_id BIGINT NOT NULL,
    certificate_number VARCHAR(40) NOT NULL,
    issue_date DATE NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_certificates_number UNIQUE (certificate_number),
    CONSTRAINT uk_certificates_submission UNIQUE (submission_id),
    CONSTRAINT fk_cert_participant FOREIGN KEY (participant_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_cert_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_cert_submission FOREIGN KEY (submission_id) REFERENCES run_submissions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
