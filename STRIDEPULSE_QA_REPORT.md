# StridePulse End-to-End QA & Live Verification Report

**Project:** StridePulse — Virtual Run Management & Participant Tracking System  
**Workspace:** `C:\Users\user\OneDrive\Desktop\mi`  
**Audit Date:** 2026-11-29  
**Tech Stack Verified:** Java 21 (`21.0.13.1`, release 17 target), Spring Boot `3.4.5`, Maven `3.10.2`, MySQL Server `8.0.46`, Spring Data JPA / Hibernate `6.6.13.Final`, HikariCP, Spring Security + JJWT `0.12.6`, OpenPDF `2.0.3`, HTML5 / CSS3 / Vanilla ES Modules.

---

## 1. Overall Project Health Summary

**Readiness Verdict:** **READY FOR LIVE DEMONSTRATION** *(Backend, MySQL `stridepulse`, JWT/RBAC, OpenPDF certificates, and REST APIs verified live on port `8080`; note below on Chrome DevTools UI check and admin participant directory gap)*

| Area | Status | Summary |
| :--- | :--- | :--- |
| **Project Structure & Configuration** | **PASS** | Clean separation across `backend/`, `frontend/`, `database/schema/`, and `scripts/`. `.env` import and `dev` profile verified. |
| **Backend Compilation & Unit/Slice Tests** | **PASS** | `mvn test` (`C:\Tools\apache-maven-3.10.2\bin\mvn.cmd`): **24 / 24 tests passed** (`0` failures, `0` errors, `0` skipped); fat JAR built (`BUILD SUCCESS`). |
| **`mvn clean` Lifecycle** | **FAIL** | `mvn clean test` failed deleting `backend\target\classes\com\virtualrun\platform\auth\dto` due to a Windows/OneDrive/IDE file lock. |
| **Spring Boot Live Startup (`mvn spring-boot:run`)** | **PASS** | Started Tomcat on port `8080` (`Started VirtualRunApplication in 9.15 seconds`), active profile `"dev"`, zero startup errors. |
| **MySQL Database Connectivity & Schema (`stridepulse`)** | **PASS** | Connected to MySQL `8.0.46` on `localhost:3306`; `01_create_tables.sql` created all 5 tables (`users`, `events`, `event_registrations`, `run_submissions`, `certificates`); live CRUD verified. |
| **JWT Authentication & RBAC Security** | **PASS** | Registration (`201`, `PARTICIPANT`), login (`200` Bearer JWT), invalid login (`401`), missing/tampered token (`401`), participant blocked from `/api/admin/**` (`403`), admin allowed (`200`/`201`). |
| **REST API Endpoints (Live HTTP + MySQL)** | **PASS** | All core endpoints verified live against `:8080` + MySQL `stridepulse` (see Section 5). |
| **Frontend Static Serving & Module Checks** | **PARTIAL** | All 9 HTML pages (`certificate.html` singular), CSS, 4 JPEGs, and 21 ES modules served HTTP `200` (`0` missing DOM IDs, `0` ESM parse/export errors); interactive Chrome DevTools check **NOT TESTED** (`DevToolsActivePort` disabled). |
| **End-to-End Integration Workflows (1–5)** | **PASS / PARTIAL** | Workflows 1–4 **PASS** end-to-end via `scripts/verify_e2e_journey.py` + live API calls; Workflow 5 (`Admin Manage Events & Submissions`) **PASS** (`admin.html` has no separate user-directory endpoint). |

---

## 2. Backend Build, Startup & Health Results

| Check | Status | Observed Result |
| :--- | :--- | :--- |
| `mvn test` (`C:\Tools\apache-maven-3.10.2\bin\mvn.cmd`) | **PASS** | **24 / 24 tests passed**: `VirtualRunApiControllerTest` (7), `HealthControllerTest` (3), `JwtServiceTest` (3), `RunSubmissionAndLeaderboardServiceTest` (11). |
| `mvn clean test` | **FAIL** | Blocked by Windows/OneDrive/IDE lock on `backend\target\classes`. |
| `mvn spring-boot:run` | **PASS** | Bound `0.0.0.0:8080` (`PID 16540`), loaded `.env`, activated `"dev"`, connected `VirtualRunHikariPool` to `stridepulse`, started in `9.15 s`. |
| `GET http://localhost:8080/actuator/health` | **PASS** | `HTTP 200`: `{"status":"UP"}` |
| `GET http://localhost:8080/api/health` | **PASS** | `HTTP 200`: `{"status":"UP","service":"virtual-run-platform","version":"0.1.0-SNAPSHOT",...,"database":{"status":"CONNECTED","engine":"MySQL","databaseName":"stridepulse","serverVersion":"8.0.46","responseTimeMs":1,...}}` |
| CORS (`Origin: http://localhost:5500` on `/api/health`) | **PASS** | Returned `Access-Control-Allow-Origin: http://localhost:5500` on `/api/**`. |

---

## 3. MySQL Database Testing Results

- **Connectivity:** MySQL `8.0.46` (`0.0.0.0:3306`) connected (`SELECT DATABASE() -> stridepulse`, `VERSION() -> 8.0.46`).
- **Schema Execution:** [01_create_tables.sql](file:///C:/Users/user/OneDrive/Desktop/mi/database/schema/01_create_tables.sql) executed (`rc=0`) creating `users`, `events`, `event_registrations`, `run_submissions`, and `certificates`.
- **Live Persisted Row Counts After E2E Test:** `users=2`, `events=1`, `registrations=1`, `submissions=1`, `certificates=1`.

---

## 4. Live Authentication & REST API Test Matrix

| Endpoint | Method | Expected Auth | Live `:8080` + MySQL Result | Status |
| :--- | :--- | :--- | :--- | :--- |
| `/actuator/health` | `GET` | Public | `200` `{"status":"UP"}` | **PASS** |
| `/api/health` | `GET` | Public | `200` `UP` & `MySQL 8.0.46 CONNECTED` | **PASS** |
| `/api/auth/register` | `POST` | Public | `201` created participant & JWT | **PASS** |
| `/api/auth/login` | `POST` | Public | `200` valid creds; `401` invalid creds | **PASS** |
| `/api/auth/me` | `GET` | Authenticated | `200` profile; `401` no/bad token | **PASS** |
| `/api/events` | `GET` | Public | `200` event list | **PASS** |
| `/api/events/{id}` | `GET` | Public | `200` event #1 detail | **PASS** |
| `/api/admin/events` | `POST` | `ROLE_ADMIN` | `403` for `PARTICIPANT`; `201` for `ADMIN` | **PASS** |
| `/api/admin/events/{id}/status` | `PATCH` | `ROLE_ADMIN` | `200` `OPEN -> CLOSED -> OPEN` | **PASS** |
| `/api/registrations` | `POST` | Authenticated | `201` enrolled for `10K` | **PASS** |
| `/api/registrations/my` | `GET` | Authenticated | `200` participant registrations | **PASS** |
| `/api/runs` | `POST` (multipart) | Authenticated | `201` `PENDING` with PNG proof; `409` duplicate | **PASS** |
| `/api/runs/my` | `GET` | Authenticated | `200` returns submission & `/api/files/proofs/...` | **PASS** |
| `/api/files/proofs/{filename}` | `GET` | Public | `200` `image/png` with PNG magic bytes | **PASS** |
| `/api/leaderboard` | `GET` | Public | `200` `0` entries when `PENDING`, `1` after `APPROVED` | **PASS** |
| `/api/admin/submissions` | `GET` | `ROLE_ADMIN` | `403` for `PARTICIPANT` | **PASS** |
| `/api/admin/submissions/{id}` | `PATCH` | `ROLE_ADMIN` | `200` `APPROVED` & issued certificate | **PASS** |
| `/api/certificates/my` | `GET` | Authenticated | `200` `SP-2026-00001` | **PASS** |
| `/api/certificates/{code}` | `GET` | Owner / Admin | `200` certificate metadata | **PASS** |
| `/api/certificates/{code}/pdf` | `GET` | Owner / Admin | `200` valid `%PDF-` binary stream | **PASS** |
| `/api/certificates/verify/{code}` | `GET` | Public | `200` `valid=true` verification | **PASS** |

---

## 5. Security, Performance & Frontend Notes

- **Security:** `BCryptPasswordEncoder(12)`, strict `Role.PARTICIPANT` assignment on registration, `>= 32`-byte HMAC-SHA256 `JWT_SECRET`, parameterized JPA/JPQL queries, `escapeHtml` XSS escaping, `5 MB` MIME + magic-byte proof upload validation, and CORS scoped to localhost origins.
- **Performance Fixes Applied Earlier:** Eliminated N+1 queries in `EventService.listAllEvents()` (`countGroupedByEventId`) and `RunSubmissionService.listParticipantSubmissions()` (batched certificate lookup), and enforced event `endDate` deadline checks in `RegistrationService`.
- **Frontend:** All 9 HTML pages (`index.html`, `login.html`, `register.html`, `events.html`, `dashboard.html`, `submit-run.html`, `leaderboard.html`, `certificate.html`, `admin.html`) served `HTTP 200` from Spring Boot, with `0` missing DOM IDs and `21/21` valid ES modules (`config.js` `resetApiBaseUrl`, `getLocalIsoDate`, and `admin.js` CSS variable fixed). Live Chrome visual/mobile DevTools testing remains **NOT TESTED** (`DevToolsActivePort` not enabled in local Chrome).
