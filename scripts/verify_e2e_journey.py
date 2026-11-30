"""
End-to-End Integration Verification Script for StridePulse.
Exercises the complete user journey against a live Spring Boot + MySQL instance:
Health -> Participant Register & Login -> RBAC 403 Check -> Admin Login & Event Creation ->
Participant Event Registration -> Multipart Run Submission -> Leaderboard Exclusion ->
Admin Approval -> Verified Leaderboard Inclusion -> Certificate API Verification ->
Static HTML Page Serving Checks.

Usage:
  $env:ADMIN_EMAIL="admin@stridepulse.local"
  $env:ADMIN_PASSWORD="YOUR_ADMIN_PASSWORD"
  python scripts/verify_e2e_journey.py
"""

import json
import os
import sys
import time
import urllib.error
import urllib.request
import uuid

BASE_URL = os.environ.get("API_BASE_URL", "http://localhost:8080").rstrip("/")
ADMIN_EMAIL = os.environ.get("ADMIN_EMAIL", "")
ADMIN_PASSWORD = os.environ.get("ADMIN_PASSWORD", "")

# Valid 1x1 PNG image bytes for multipart upload verification
PNG_1X1_BYTES = (
    b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR\x00\x00\x00\x01\x00\x00\x00\x01"
    b"\x08\x02\x00\x00\x00\x90wS\xde\x00\x00\x00\x0cIDATx\x9cc\xf8\xcf\xc0"
    b"\x00\x00\x03\x01\x01\x00\xc9\xfe\x92\xef\x00\x00\x00\x00IEND\xaeB`\x82"
)


def request_json(method, path, body=None, token=None):
    headers = {"Accept": "application/json"}
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    if token:
        headers["Authorization"] = f"Bearer {token}"

    req = urllib.request.Request(f"{BASE_URL}{path}", data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8")
        return err.code, json.loads(raw) if raw else {}


def request_multipart(path, fields, file_field, filename, content_type, file_bytes, token):
    boundary = f"----StridePulseBoundary{uuid.uuid4().hex}"
    lines = []
    for k, v in fields.items():
        lines.append(f"--{boundary}".encode())
        lines.append(f'Content-Disposition: form-data; name="{k}"'.encode())
        lines.append(b"")
        lines.append(str(v).encode())

    lines.append(f"--{boundary}".encode())
    lines.append(
        f'Content-Disposition: form-data; name="{file_field}"; filename="{filename}"'.encode()
    )
    lines.append(f"Content-Type: {content_type}".encode())
    lines.append(b"")
    lines.append(file_bytes)
    lines.append(f"--{boundary}--".encode())
    lines.append(b"")

    payload = b"\r\n".join(lines)
    headers = {
        "Content-Type": f"multipart/form-data; boundary={boundary}",
        "Authorization": f"Bearer {token}",
        "Accept": "application/json",
    }
    req = urllib.request.Request(f"{BASE_URL}{path}", data=payload, headers=headers, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8")
        return err.code, json.loads(raw) if raw else {}


def assert_eq(actual, expected, step):
    if actual != expected:
        raise AssertionError(f"[{step}] Expected {expected!r}, got {actual!r}")


def main():
    if not ADMIN_EMAIL or not ADMIN_PASSWORD:
        print("ERROR: Set ADMIN_EMAIL and ADMIN_PASSWORD environment variables first.", file=sys.stderr)
        sys.exit(2)

    print(f"Running E2E journey against {BASE_URL} ...")

    # 1. Health & MySQL check
    status, health = request_json("GET", "/api/health")
    assert_eq(status, 200, "Health Check")
    assert_eq(health.get("status"), "UP", "Health Status")
    assert_eq(health.get("database", {}).get("status"), "CONNECTED", "MySQL Connectivity")
    print("✓ /api/health UP & MySQL CONNECTED")

    # 2. Check all 9 frontend pages served by Spring Boot
    for page in [
        "index.html", "login.html", "register.html", "events.html",
        "dashboard.html", "submit-run.html", "leaderboard.html",
        "certificate.html", "admin.html"
    ]:
        with urllib.request.urlopen(f"{BASE_URL}/{page}", timeout=10) as resp:
            assert_eq(resp.status, 200, f"Serve /{page}")
    print("✓ All 9 frontend pages served with HTTP 200")

    # 3. Register participant & verify login
    runner_email = f"runner_{int(time.time())}@example.com"
    runner_pw = "RunnerPass123!"
    status, reg = request_json("POST", "/api/auth/register", {
        "fullName": "E2E Test Runner",
        "city": "Bengaluru",
        "email": runner_email,
        "password": runner_pw,
    })
    assert_eq(status, 201, "Participant Register")
    assert_eq(reg["user"]["role"], "PARTICIPANT", "Assigned Role")

    status, login_res = request_json("POST", "/api/auth/login", {
        "email": runner_email,
        "password": runner_pw,
    })
    assert_eq(status, 200, "Participant Login")
    runner_token = login_res["token"]
    print(f"✓ Registered & logged in participant: {runner_email}")

    # 4. Verify participant cannot access admin endpoints (403)
    status, _ = request_json("GET", "/api/admin/submissions", token=runner_token)
    assert_eq(status, 403, "Participant Blocked From Admin Submissions")
    status, _ = request_json("POST", "/api/admin/events", {
        "title": "Unauthorized Event",
        "description": "Should be rejected with 403",
        "startDate": "2026-11-01",
        "endDate": "2026-12-31",
        "distances": ["5K"],
    }, token=runner_token)
    assert_eq(status, 403, "Participant Blocked From Creating Event")
    print("✓ Confirmed PARTICIPANT receives HTTP 403 on /api/admin/**")

    # 5. Admin login & create virtual event
    status, admin_login = request_json("POST", "/api/auth/login", {
        "email": ADMIN_EMAIL,
        "password": ADMIN_PASSWORD,
    })
    assert_eq(status, 200, "Admin Login")
    admin_token = admin_login["token"]

    event_title = f"E2E Verification Run {int(time.time())}"
    status, created_event = request_json("POST", "/api/admin/events", {
        "title": event_title,
        "subtitle": "Automated Verification Series",
        "description": "End-to-end virtual 10K verification run event.",
        "startDate": "2026-11-01",
        "endDate": "2026-12-31",
        "distances": ["5K", "10K"],
    }, token=admin_token)
    assert_eq(status, 201, "Admin Create Event")
    event_id = created_event["id"]
    print(f"✓ Admin created event #{event_id}: {event_title}")

    # 6. Participant registers for the event
    status, reg_event = request_json("POST", "/api/registrations", {
        "eventId": event_id,
        "selectedDistance": "10K",
    }, token=runner_token)
    assert_eq(status, 201, "Participant Event Registration")
    print("✓ Participant registered for 10K category")

    # 7. Participant submits run + proof PNG
    status, submission = request_multipart(
        "/api/runs",
        fields={
            "eventId": event_id,
            "category": "10K",
            "distanceKm": "10.08",
            "durationSeconds": "2745",
            "runDate": "2026-11-28",
            "notes": "Automated E2E verification run",
        },
        file_field="proofScreenshot",
        filename="proof.png",
        content_type="image/png",
        file_bytes=PNG_1X1_BYTES,
        token=runner_token,
    )
    assert_eq(status, 201, "Submit Run Multipart")
    assert_eq(submission["status"], "PENDING", "Initial Submission Status")
    submission_id = submission["id"]
    print(f"✓ Run submission #{submission_id} created with status PENDING")

    # 8. Confirm duplicate submission is blocked with 409 Conflict
    dup_status, _ = request_multipart(
        "/api/runs",
        fields={
            "eventId": event_id,
            "category": "10K",
            "distanceKm": "10.08",
            "durationSeconds": "2600",
            "runDate": "2026-11-28",
        },
        file_field="proofScreenshot",
        filename="proof2.png",
        content_type="image/png",
        file_bytes=PNG_1X1_BYTES,
        token=runner_token,
    )
    assert_eq(dup_status, 409, "Block Duplicate Active Submission")
    print("✓ Confirmed duplicate active submission rejected with HTTP 409")

    # 9. Confirm PENDING run is NOT on leaderboard yet
    status, board_before = request_json("GET", f"/api/leaderboard?eventId={event_id}")
    assert_eq(status, 200, "Leaderboard Before Approval")
    assert_eq(len(board_before), 0, "Pending Run Excluded From Leaderboard")
    print("✓ Verified PENDING submission does not appear on leaderboard")

    # 10. Admin approves submission
    status, approved = request_json("PATCH", f"/api/admin/submissions/{submission_id}", {
        "decision": "APPROVED",
        "note": "E2E proof verified",
    }, token=admin_token)
    assert_eq(status, 200, "Admin Approve Submission")
    assert_eq(approved["status"], "APPROVED", "Approved Status")
    print(f"✓ Admin approved submission #{submission_id}")

    # 11. Confirm APPROVED run appears on leaderboard
    status, board_after = request_json("GET", f"/api/leaderboard?eventId={event_id}")
    assert_eq(status, 200, "Leaderboard After Approval")
    assert_eq(len(board_after), 1, "Approved Run Included On Leaderboard")
    assert_eq(board_after[0]["runnerName"], "E2E Test Runner", "Leaderboard Runner Name")
    print("✓ Verified APPROVED submission appears on leaderboard")

    # 12. Confirm certificate generated, publicly verifiable, and downloadable as PDF
    status, certs = request_json("GET", "/api/certificates/my", token=runner_token)
    assert_eq(status, 200, "List Participant Certificates")
    assert_eq(len(certs), 1, "Issued Certificate Count")
    cert_no = certs[0]["certificateNumber"]

    status, cert_verify = request_json("GET", f"/api/certificates/verify/{cert_no}")
    assert_eq(status, 200, "Public Certificate Verification")
    assert_eq(cert_verify["valid"], True, "Certificate Valid Flag")
    assert_eq(cert_verify["eventTitle"], event_title, "Certificate Event Title")

    pdf_req = urllib.request.Request(
        f"{BASE_URL}/api/certificates/{cert_no}/pdf",
        headers={"Authorization": f"Bearer {runner_token}", "Accept": "application/pdf"},
        method="GET",
    )
    with urllib.request.urlopen(pdf_req, timeout=10) as pdf_resp:
        assert_eq(pdf_resp.status, 200, "Download Certificate PDF")
        pdf_bytes = pdf_resp.read()
        if not pdf_bytes.startswith(b"%PDF-"):
            raise AssertionError("Downloaded file is not a valid PDF header (%PDF-)")
    print(f"✓ Verified public verification & PDF download for certificate: {cert_no}")

    print("\nALL E2E JOURNEY CHECKS PASSED!")


if __name__ == "__main__":
    main()
