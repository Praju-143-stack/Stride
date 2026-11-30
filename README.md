# Virtual Run Management & Participant Tracking System (StridePulse)

A full-stack virtual running event management platform built with **Spring Boot**, **Spring Security (JWT + RBAC)**, **Spring Data JPA**, **MySQL**, and **HTML5 / CSS3 / Vanilla JavaScript**.

## Architecture & Key Modules

- `frontend/`: Complete 8-page responsive web client (`index.html`, `login.html`, `register.html`, `events.html`, `dashboard.html`, `submit-run.html`, `leaderboard.html`, `admin.html`) with isolated sample preview data (`js/data/preview-data.js`) and modular Spring Boot REST services (`js/services/`).
- `database/schema/`:
  - `00_init_database.sql`: Creates `virtual_run_db` (`utf8mb4`) and a least-privilege application user.
  - `01_create_tables.sql`: Creates `users`, `events`, `event_registrations`, `run_submissions`, and `certificates`.
- `backend/`: Spring Boot 3.4.5 (Java 17) REST API server:
  - **Entities & Repositories:** `User`, `Event`, `EventRegistration`, `RunSubmission`, `Certificate`
  - **Security:** Stateless JWT authentication (`JwtService`, `JwtAuthenticationFilter`), BCrypt password hashing, and `PARTICIPANT` / `ADMIN` role-based access control (`SecurityConfig`).
  - **REST APIs:**
    - `GET /api/health` — Live backend & MySQL health diagnostic
    - `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`
    - `GET /api/events`, `GET /api/events/{id}`
    - `POST /api/admin/events`, `PATCH /api/admin/events/{id}/status` (`ADMIN` only)
    - `POST /api/registrations`, `GET /api/registrations/my`
    - `POST /api/runs` (multipart proof screenshot upload), `GET /api/runs/my`, `GET /api/files/proofs/{filename}`
    - `GET /api/admin/submissions`, `PATCH /api/admin/submissions/{id}` (`ADMIN` only — approves/rejects & issues `Certificate` on approval)
    - `GET /api/leaderboard` — Verified (`APPROVED`-only) rankings
    - `GET /api/certificates/my`, `GET /api/certificates/{certificateNumber}`

## How to Run the Backend

### 1. Prerequisites
Install **Java JDK 17** (or 21), **Apache Maven 3.9+**, and **MySQL 8.0+**.

### 2. Initialize MySQL Database & Schema
```powershell
mysql -u root -p < database/schema/00_init_database.sql
mysql -u root -p < database/schema/01_create_tables.sql
```
*(Update `CHANGE_ME_STRONG_PASSWORD` in `00_init_database.sql` first.)*

### 3. Configure Environment Variables (PowerShell or `.env`)
Copy `.env.example` to `.env` (gitignored and automatically imported by Spring Boot) or export in PowerShell:
```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="3306"
$env:DB_NAME="stridepulse"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
$env:JWT_SECRET="replace-this-with-a-64-char-random-secret-key-for-hmac-sha256-signing"

# Optional: provision an initial ADMIN user on first startup
$env:ADMIN_EMAIL="admin@stridepulse.local"
$env:ADMIN_PASSWORD="YOUR_ADMIN_PASSWORD"
```

### 4. Run Tests & Start the Server
```powershell
cd backend
mvn test
mvn spring-boot:run
```

### 5. Connect the Frontend to the Live Backend
1. Open `http://localhost:8080/index.html` in your browser.
2. Click **"Switch to Live API"** in the top banner so the frontend routes all requests directly to the Spring Boot REST APIs instead of sample preview data.
