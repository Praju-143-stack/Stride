-- =============================================================================
-- Virtual Run Management & Participant Tracking System
-- Phase 1: Database Initialization Script
-- =============================================================================
-- Run this script as a MySQL privileged user (e.g., root) once on your local
-- MySQL instance. Replace the placeholder password before running.

CREATE DATABASE IF NOT EXISTS stridepulse
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Create a dedicated least-privilege application user (recommended over root)
CREATE USER IF NOT EXISTS 'virtualrun_user'@'localhost'
  IDENTIFIED BY 'CHANGE_ME_STRONG_PASSWORD';

GRANT ALL PRIVILEGES ON stridepulse.* TO 'virtualrun_user'@'localhost';
FLUSH PRIVILEGES;

-- Quick verification
USE stridepulse;
SELECT DATABASE() AS active_database, VERSION() AS mysql_version;
