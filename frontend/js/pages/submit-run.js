import { apiRequest } from "../api.js";
import { getAuthToken } from "../config.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { communityService } from "../services/community-service.js";
import { gpsService } from "../services/gps-service.js";
import { runService } from "../services/run-service.js";
import { drawRouteOnCanvas, haversineKm } from "../ui/route-map.js";
import { openEmergencyModal } from "../ui/emergency-modal.js";
import {
    clearAlert,
    escapeHtml,
    getLocalIsoDate,
    initSharedLayout,
    renderBackendOfflineBanner,
    renderUnauthorizedPanel,
    setButtonLoading,
    setFieldError,
    showAlert
} from "../ui/layout.js";

const submitRunContainer = document.getElementById("submitRunContainer");
const submitRunContent = document.getElementById("submitRunContent");
const submitOfflineBanner = document.getElementById("submitOfflineBanner");
const gpsTrackerSection = document.getElementById("gpsTrackerSection");

const form = document.getElementById("submitRunForm");
const alertBox = document.getElementById("submitRunAlert");
const eventSelect = document.getElementById("runEventSelect");
const categorySelect = document.getElementById("runCategorySelect");
const distanceInput = document.getElementById("runDistanceKm");
const durationInput = document.getElementById("runDuration");
const dateInput = document.getElementById("runDate");
const notesInput = document.getElementById("runNotes");
const dropzone = document.getElementById("uploadDropzone");
const fileInput = document.getElementById("proofFileInput");
const selectedFileName = document.getElementById("selectedFileName");
const previewImg = document.getElementById("proofPreviewImg");
const paceOutput = document.getElementById("calculatedPace");
const submitBtn = document.getElementById("submitRunBtn");
const submissionSourceBadge = document.getElementById("submissionSourceBadge");
const proofOptionalHint = document.getElementById("proofOptionalHint");

const uploadProgressWrap = document.getElementById("uploadProgressWrap");
const uploadProgressLabel = document.getElementById("uploadProgressLabel");
const uploadProgressPct = document.getElementById("uploadProgressPct");
const uploadProgressBar = document.getElementById("uploadProgressBar");

// GPS & Step Counter Elements
const trackerSessionBadge = document.getElementById("trackerSessionBadge");
const gpsPermissionBadge = document.getElementById("gpsPermissionBadge");
const gpsSignalBadge = document.getElementById("gpsSignalBadge");
const stepSensorBadge = document.getElementById("stepSensorBadge");
const gpsTrackerAlert = document.getElementById("gpsTrackerAlert");
const gpsDistanceValue = document.getElementById("gpsDistanceValue");
const gpsDurationValue = document.getElementById("gpsDurationValue");
const gpsCurrentPaceValue = document.getElementById("gpsCurrentPaceValue");
const gpsAvgPaceValue = document.getElementById("gpsAvgPaceValue");
const gpsCaloriesValue = document.getElementById("gpsCaloriesValue");
const gpsStepsValue = document.getElementById("gpsStepsValue");
const startGpsRunBtn = document.getElementById("startGpsRunBtn");
const pauseGpsRunBtn = document.getElementById("pauseGpsRunBtn");
const resumeGpsRunBtn = document.getElementById("resumeGpsRunBtn");
const finishGpsRunBtn = document.getElementById("finishGpsRunBtn");
const enableMotionBtn = document.getElementById("enableMotionBtn");
const manualStepsInput = document.getElementById("manualStepsInput");
const gpsRouteCanvas = document.getElementById("gpsRouteCanvas");

const postRunCommunityPanel = document.getElementById("postRunCommunityPanel");
const postRunCommunityCards = document.getElementById("postRunCommunityCards");

const MAX_FILE_BYTES = 5 * 1024 * 1024;
const ALLOWED_TYPES = ["image/png", "image/jpeg", "image/webp"];
const MAX_ACCEPTED_ACCURACY_M = 100;
const MAX_SPEED_KMH = 45;
const STEP_DELTA_THRESHOLD = 2.2;
const STEP_COOLDOWN_MS = 320;

let selectedFile = null;
let myRegistrations = [];
let isOfflineDemo = false;

// Live GPS Run State
let trackerState = "IDLE"; // IDLE | ACTIVE | PAUSED | FINISHED
let activeGpsRunId = null;
let gpsWatchId = null;
let timerIntervalId = null;
let syncIntervalId = null;
let activeStartedAtMs = 0;
let accumulatedMs = 0;
let startLocalIsoDateTime = null;
let endLocalIsoDateTime = null;

let routePoints = [];
let unsyncedPoints = [];
let gpsDistanceKm = 0;
let currentPaceText = "— /km";

// Best-effort Motion Step Counter State
let motionSupported = typeof window !== "undefined" && "DeviceMotionEvent" in window;
let motionPermissionGranted = false;
let stepSource = "UNAVAILABLE"; // DEVICE_MOTION | MANUAL_FALLBACK | UNAVAILABLE
let sensorSteps = 0;
let filteredGravity = 9.81;
let lastStepTs = 0;

function toLocalDateTimeIso(date = new Date()) {
    const pad = (n) => String(n).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

function formatHms(totalSeconds) {
    const s = Math.max(0, Math.floor(totalSeconds));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const sec = s % 60;
    return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(sec).padStart(2, "0")}`;
}

function formatPace(distanceKm, durationSeconds) {
    if (!distanceKm || distanceKm <= 0.01 || !durationSeconds || durationSeconds <= 0) return "— /km";
    const secPerKm = Math.round(durationSeconds / distanceKm);
    const mins = Math.floor(secPerKm / 60);
    const secs = secPerKm % 60;
    return `${mins}:${String(secs).padStart(2, "0")} /km`;
}

function getEffectiveElapsedSeconds() {
    const runningMs = trackerState === "ACTIVE" ? (Date.now() - activeStartedAtMs) : 0;
    return Math.max(0, Math.floor((accumulatedMs + runningMs) / 1000));
}

function getEffectiveSteps() {
    const manual = Number(manualStepsInput?.value);
    if (Number.isFinite(manual) && manual > 0 && stepSource !== "DEVICE_MOTION") {
        stepSource = "MANUAL_FALLBACK";
        return Math.round(manual);
    }
    if (sensorSteps > 0) {
        return sensorSteps;
    }
    if (Number.isFinite(manual) && manual > 0) {
        stepSource = "MANUAL_FALLBACK";
        return Math.round(manual);
    }
    return 0;
}

function updateTrackerDisplay() {
    const elapsedSec = getEffectiveElapsedSeconds();
    const calories = Math.round(gpsDistanceKm * 62);
    const steps = getEffectiveSteps();

    gpsDistanceValue.textContent = `${gpsDistanceKm.toFixed(2)} km`;
    gpsDurationValue.textContent = formatHms(elapsedSec);
    gpsCurrentPaceValue.textContent = trackerState === "ACTIVE" ? currentPaceText : "— /km";
    gpsAvgPaceValue.textContent = formatPace(gpsDistanceKm, elapsedSec);
    gpsCaloriesValue.textContent = `${calories} kcal`;
    gpsStepsValue.textContent = stepSource === "UNAVAILABLE" && steps === 0
        ? "Unavailable"
        : `${steps.toLocaleString()}${stepSource === "MANUAL_FALLBACK" ? " (Manual)" : " (Est.)"}`;
}

function updateTrackerButtons() {
    startGpsRunBtn.classList.toggle("hidden", trackerState !== "IDLE" && trackerState !== "FINISHED");
    pauseGpsRunBtn.classList.toggle("hidden", trackerState !== "ACTIVE");
    resumeGpsRunBtn.classList.toggle("hidden", trackerState !== "PAUSED");
    finishGpsRunBtn.classList.toggle("hidden", trackerState !== "ACTIVE" && trackerState !== "PAUSED");
    trackerSessionBadge.textContent = trackerState;
}

function handleDeviceMotion(event) {
    if (trackerState !== "ACTIVE") return;
    const acc = event.accelerationIncludingGravity || event.acceleration;
    if (!acc || (acc.x == null && acc.y == null && acc.z == null)) return;

    const x = Number(acc.x || 0);
    const y = Number(acc.y || 0);
    const z = Number(acc.z || 0);
    const mag = Math.sqrt(x * x + y * y + z * z);

    // Low-pass gravity baseline + threshold crossing with cooldown to avoid double counting
    filteredGravity = 0.85 * filteredGravity + 0.15 * mag;
    const delta = mag - filteredGravity;
    const now = Date.now();
    if (delta > STEP_DELTA_THRESHOLD && (now - lastStepTs) > STEP_COOLDOWN_MS) {
        lastStepTs = now;
        sensorSteps += 1;
        stepSource = "DEVICE_MOTION";
        updateTrackerDisplay();
    }
}

async function initMotionSensorStatus() {
    if (!motionSupported) {
        stepSource = "UNAVAILABLE";
        stepSensorBadge.textContent = "Step sensor unavailable";
        return;
    }
    if (typeof DeviceMotionEvent.requestPermission === "function") {
        enableMotionBtn.classList.remove("hidden");
        stepSensorBadge.textContent = "Motion Sensor: iOS Permission Required";
        return;
    }
    motionPermissionGranted = true;
    stepSource = "DEVICE_MOTION";
    stepSensorBadge.textContent = "Motion Sensor: Supported (Est.)";
    window.addEventListener("devicemotion", handleDeviceMotion);
}

enableMotionBtn?.addEventListener("click", async () => {
    try {
        const res = await DeviceMotionEvent.requestPermission();
        if (res === "granted") {
            motionPermissionGranted = true;
            stepSource = "DEVICE_MOTION";
            stepSensorBadge.textContent = "Motion Sensor: Granted (Est.)";
            enableMotionBtn.classList.add("hidden");
            window.addEventListener("devicemotion", handleDeviceMotion);
        } else {
            stepSource = "UNAVAILABLE";
            stepSensorBadge.textContent = "Motion Sensor: Permission Denied";
        }
    } catch {
        stepSource = "UNAVAILABLE";
        stepSensorBadge.textContent = "Step sensor unavailable";
    }
});

async function checkLocationPermission() {
    if (!("geolocation" in navigator)) {
        gpsPermissionBadge.textContent = "Location Permission: Unsupported";
        gpsSignalBadge.textContent = "GPS Signal: Unavailable";
        return;
    }
    if (navigator.permissions?.query) {
        try {
            const status = await navigator.permissions.query({ name: "geolocation" });
            gpsPermissionBadge.textContent = `Location Permission: ${status.state.toUpperCase()}`;
            status.onchange = () => {
                gpsPermissionBadge.textContent = `Location Permission: ${status.state.toUpperCase()}`;
            };
        } catch {
            gpsPermissionBadge.textContent = "Location Permission: Ready";
        }
    } else {
        gpsPermissionBadge.textContent = "Location Permission: Ready";
    }
}

function onGpsPosition(position) {
    if (trackerState !== "ACTIVE") return;
    const { latitude, longitude, accuracy } = position.coords;
    const ts = position.timestamp || Date.now();

    gpsPermissionBadge.textContent = "Location Permission: GRANTED";
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return;

    if (Number.isFinite(accuracy) && accuracy > MAX_ACCEPTED_ACCURACY_M) {
        gpsSignalBadge.textContent = `GPS Signal: Weak (±${Math.round(accuracy)}m, skipped)`;
        return;
    }

    gpsSignalBadge.textContent = `GPS Signal: Active (±${Math.round(accuracy || 0)}m)`;
    const pt = { lat: Number(latitude.toFixed(6)), lng: Number(longitude.toFixed(6)), ts, accuracy: accuracy || 0 };

    if (routePoints.length > 0) {
        const prev = routePoints[routePoints.length - 1];
        if (pt.ts <= prev.ts) return;
        const segmentKm = haversineKm(prev.lat, prev.lng, pt.lat, pt.lng);
        const dtHours = Math.max(0.00027, (pt.ts - prev.ts) / 3_600_000);
        const speedKmh = segmentKm / dtHours;
        if (speedKmh > MAX_SPEED_KMH) {
            // Reject impossible GPS jump
            return;
        }
        gpsDistanceKm += segmentKm;
        if (segmentKm > 0.003) {
            currentPaceText = formatPace(segmentKm, Math.max(1, (pt.ts - prev.ts) / 1000));
        }
    }

    routePoints.push(pt);
    unsyncedPoints.push(pt);
    drawRouteOnCanvas(gpsRouteCanvas, routePoints);
    updateTrackerDisplay();
}

function onGpsError(err) {
    if (err.code === 1) {
        gpsPermissionBadge.textContent = "Location Permission: DENIED";
        gpsSignalBadge.textContent = "GPS Signal: Permission Denied";
        showAlert(
            gpsTrackerAlert,
            "error",
            "Location permission was denied. Enable browser location access or upload a watch screenshot below."
        );
    } else {
        gpsSignalBadge.textContent = "GPS Signal: Unavailable";
        showAlert(
            gpsTrackerAlert,
            "warn",
            "GPS signal is temporarily unavailable. Check outdoor signal or use screenshot submission below."
        );
    }
}

function startWatchers() {
    if ("geolocation" in navigator && gpsWatchId === null) {
        gpsWatchId = navigator.geolocation.watchPosition(onGpsPosition, onGpsError, {
            enableHighAccuracy: true,
            maximumAge: 2000,
            timeout: 10000
        });
    }
    if (timerIntervalId === null) {
        timerIntervalId = window.setInterval(updateTrackerDisplay, 1000);
    }
    if (syncIntervalId === null && activeGpsRunId && !isOfflineDemo) {
        syncIntervalId = window.setInterval(syncUnsyncedPoints, 10000);
    }
}

function stopWatchers() {
    if (gpsWatchId !== null && "geolocation" in navigator) {
        navigator.geolocation.clearWatch(gpsWatchId);
        gpsWatchId = null;
    }
    if (timerIntervalId !== null) {
        window.clearInterval(timerIntervalId);
        timerIntervalId = null;
    }
    if (syncIntervalId !== null) {
        window.clearInterval(syncIntervalId);
        syncIntervalId = null;
    }
}

async function syncUnsyncedPoints() {
    if (!activeGpsRunId || isOfflineDemo || (!unsyncedPoints.length && trackerState !== "ACTIVE")) return;
    const batch = [...unsyncedPoints];
    try {
        await gpsService.trackRun(activeGpsRunId, {
            points: batch,
            elapsedSeconds: getEffectiveElapsedSeconds(),
            estimatedSteps: getEffectiveSteps(),
            stepSource
        });
        unsyncedPoints = unsyncedPoints.slice(batch.length);
    } catch {
        // Keep unsyncedPoints buffered in memory and retry on next sync or finish
    }
}

async function loadPostRunCommunityRecommendations() {
    if (!postRunCommunityPanel || !postRunCommunityCards) return;
    try {
        const activities = (await communityService.listActivities()) || [];
        const upcoming = activities.filter((a) => a.status === "OPEN" || a.status === "UPCOMING").slice(0, 3);
        if (!upcoming.length) return;

        postRunCommunityCards.innerHTML = upcoming.map((act) => `
            <article class="card" style="padding: 1rem;">
                <span class="badge badge-eco">${escapeHtml(act.categoryName)}</span>
                <h3 style="margin: 0.6rem 0 0.35rem; font-size: 1.02rem;">${escapeHtml(act.title)}</h3>
                <p class="section-sub" style="font-size: 0.82rem; margin-bottom: 0.75rem;">
                    ${escapeHtml(act.activityDate)} · ${escapeHtml(act.location)}
                </p>
                <a href="community.html?activityId=${encodeURIComponent(act.id)}" class="btn btn-sm btn-outline btn-block">
                    Explore Activity (${act.availableSlots} slots left)
                </a>
            </article>
        `).join("");
        postRunCommunityPanel.classList.remove("hidden");
    } catch {
        // Optional post-run suggestions never block run submission
    }
}

startGpsRunBtn?.addEventListener("click", async () => {
    clearAlert(gpsTrackerAlert);
    if (!("geolocation" in navigator)) {
        showAlert(gpsTrackerAlert, "error", "Browser Geolocation API is unavailable on this device.");
        return;
    }

    // Request permission explicitly before starting
    setButtonLoading(startGpsRunBtn, true, "Requesting GPS...", "Start Run");
    try {
        await new Promise((resolve, reject) => {
            navigator.geolocation.getCurrentPosition(
                (pos) => {
                    gpsPermissionBadge.textContent = "Location Permission: GRANTED";
                    routePoints = [{
                        lat: Number(pos.coords.latitude.toFixed(6)),
                        lng: Number(pos.coords.longitude.toFixed(6)),
                        ts: pos.timestamp || Date.now(),
                        accuracy: pos.coords.accuracy || 0
                    }];
                    unsyncedPoints = [...routePoints];
                    resolve(pos);
                },
                (err) => reject(err),
                { enableHighAccuracy: true, timeout: 10000 }
            );
        });
    } catch (err) {
        onGpsError(err);
        setButtonLoading(startGpsRunBtn, false, "Requesting GPS...", "Start Run");
        return;
    }

    if (getAuthToken() && !isOfflineDemo) {
        try {
            const started = await gpsService.startRun({
                eventId: eventSelect.value ? Number(eventSelect.value) : null,
                category: categorySelect.value || ""
            });
            activeGpsRunId = started.id;
        } catch (error) {
            showAlert(gpsTrackerAlert, "warn", `Tracking locally (${error.message}).`);
        }
    }

    gpsDistanceKm = 0;
    accumulatedMs = 0;
    sensorSteps = 0;
    currentPaceText = "— /km";
    startLocalIsoDateTime = toLocalDateTimeIso(new Date());
    endLocalIsoDateTime = null;
    activeStartedAtMs = Date.now();
    trackerState = "ACTIVE";

    setButtonLoading(startGpsRunBtn, false, "Requesting GPS...", "Start Run");
    updateTrackerButtons();
    drawRouteOnCanvas(gpsRouteCanvas, routePoints);
    updateTrackerDisplay();
    startWatchers();
});

pauseGpsRunBtn?.addEventListener("click", async () => {
    if (trackerState !== "ACTIVE") return;
    accumulatedMs += Date.now() - activeStartedAtMs;
    trackerState = "PAUSED";
    stopWatchers();
    updateTrackerButtons();
    updateTrackerDisplay();

    if (activeGpsRunId && !isOfflineDemo) {
        try {
            await syncUnsyncedPoints();
            await gpsService.updateStatus(activeGpsRunId, {
                status: "PAUSED",
                elapsedSeconds: getEffectiveElapsedSeconds(),
                estimatedSteps: getEffectiveSteps(),
                stepSource
            });
        } catch {
            // Local pause continues safely if temporarily offline
        }
    }
});

resumeGpsRunBtn?.addEventListener("click", async () => {
    if (trackerState !== "PAUSED") return;
    activeStartedAtMs = Date.now();
    trackerState = "ACTIVE";
    updateTrackerButtons();
    updateTrackerDisplay();
    startWatchers();

    if (activeGpsRunId && !isOfflineDemo) {
        try {
            await gpsService.updateStatus(activeGpsRunId, {
                status: "ACTIVE",
                elapsedSeconds: getEffectiveElapsedSeconds(),
                estimatedSteps: getEffectiveSteps(),
                stepSource
            });
        } catch {
            // Safe resume locally
        }
    }
});

finishGpsRunBtn?.addEventListener("click", async () => {
    if (trackerState !== "ACTIVE" && trackerState !== "PAUSED") return;
    if (trackerState === "ACTIVE") {
        accumulatedMs += Date.now() - activeStartedAtMs;
    }
    stopWatchers();
    trackerState = "FINISHED";
    endLocalIsoDateTime = toLocalDateTimeIso(new Date());
    updateTrackerButtons();

    const elapsedSec = Math.max(1, getEffectiveElapsedSeconds());
    const steps = getEffectiveSteps();
    const calories = Math.round(gpsDistanceKm * 62);

    if (activeGpsRunId && !isOfflineDemo) {
        setButtonLoading(finishGpsRunBtn, true, "Saving Run...", "Finish Run");
        try {
            const finished = await gpsService.finishRun(activeGpsRunId, {
                points: unsyncedPoints,
                elapsedSeconds: elapsedSec,
                estimatedSteps: steps,
                stepSource,
                estimatedCalories: calories,
                eventId: eventSelect.value ? Number(eventSelect.value) : null,
                category: categorySelect.value || "",
                notes: notesInput.value.trim(),
                submitToEvent: false
            });
            unsyncedPoints = [];
            gpsDistanceKm = Number(finished.distanceKm ?? gpsDistanceKm);
        } catch (error) {
            showAlert(gpsTrackerAlert, "warn", `Saved locally; server sync error: ${error.message}`);
        } finally {
            setButtonLoading(finishGpsRunBtn, false, "Saving Run...", "Finish Run");
        }
    }

    // Populate submission form automatically for admin verification
    distanceInput.value = gpsDistanceKm.toFixed(2);
    durationInput.value = formatHms(elapsedSec);
    dateInput.value = getLocalIsoDate();
    submissionSourceBadge.textContent = selectedFile ? "GPS_WITH_PROOF" : "GPS_TRACKER";
    proofOptionalHint?.classList.remove("hidden");
    updatePacePreview();
    updateTrackerDisplay();
    showAlert(
        gpsTrackerAlert,
        "success",
        `Run finished (${gpsDistanceKm.toFixed(2)} km in ${formatHms(elapsedSec)}). Select your event below and submit for verification!`
    );
    await loadPostRunCommunityRecommendations();
});

manualStepsInput?.addEventListener("input", updateTrackerDisplay);

function parseDurationToSeconds(text) {
    const match = /^(\d{2}):([0-5]\d):([0-5]\d)$/.exec(text.trim());
    if (!match) return null;
    return Number(match[1]) * 3600 + Number(match[2]) * 60 + Number(match[3]);
}

function updatePacePreview() {
    const km = Number(distanceInput.value);
    const totalSeconds = parseDurationToSeconds(durationInput.value);
    if (!km || km <= 0 || !totalSeconds || totalSeconds <= 0) {
        paceOutput.textContent = "— /km";
        return;
    }
    const secPerKm = Math.round(totalSeconds / km);
    const mins = Math.floor(secPerKm / 60);
    const secs = secPerKm % 60;
    paceOutput.textContent = `${mins}:${String(secs).padStart(2, "0")} /km`;
}

function handleSelectedFile(file) {
    if (!file) return;
    if (!ALLOWED_TYPES.includes(file.type)) {
        setFieldError("proofFileInput", "Only PNG, JPG, or WEBP images are allowed.");
        selectedFile = null;
        previewImg.classList.add("hidden");
        selectedFileName.textContent = "Invalid file type";
        return;
    }
    if (file.size > MAX_FILE_BYTES) {
        setFieldError("proofFileInput", "File exceeds the 5 MB limit.");
        selectedFile = null;
        previewImg.classList.add("hidden");
        selectedFileName.textContent = "File too large";
        return;
    }

    setFieldError("proofFileInput", "");
    selectedFile = file;
    selectedFileName.textContent = `${file.name} (${(file.size / 1024).toFixed(1)} KB)`;
    if (trackerState === "FINISHED" && routePoints.length >= 2) {
        submissionSourceBadge.textContent = "GPS_WITH_PROOF";
    }

    const reader = new FileReader();
    reader.onload = (e) => {
        previewImg.src = e.target.result;
        previewImg.classList.remove("hidden");
    };
    reader.readAsDataURL(file);
}

function setProgress(pct, label) {
    uploadProgressWrap.classList.remove("hidden");
    uploadProgressLabel.textContent = label;
    uploadProgressPct.textContent = `${pct}%`;
    uploadProgressBar.style.transform = `scaleX(${Math.min(1, Math.max(0, pct / 100)).toFixed(3)})`;
}

function syncRegisteredCategory() {
    const match = myRegistrations.find((r) => String(r.eventId) === eventSelect.value);
    if (match) {
        if (!Array.from(categorySelect.options).some((opt) => opt.value === match.selectedDistance)) {
            const opt = document.createElement("option");
            opt.value = match.selectedDistance;
            opt.textContent = match.selectedDistance;
            categorySelect.appendChild(opt);
        }
        categorySelect.value = match.selectedDistance;
        categorySelect.disabled = true;
    } else {
        categorySelect.disabled = false;
    }
}

async function populateRegisteredEvents() {
    submitOfflineBanner.classList.add("hidden");
    clearAlert(alertBox);

    if (!getAuthToken()) {
        try {
            await apiRequest("/api/health");
            gpsTrackerSection?.classList.add("hidden");
            submitRunContent.classList.remove("submit-grid");
            renderUnauthorizedPanel(submitRunContent, "Sign in to use the live GPS tracker or submit run proofs.");
        } catch (err) {
            if (err.status === 0) {
                isOfflineDemo = true;
                myRegistrations = PREVIEW_DATA.registrations;
                renderBackendOfflineBanner(submitOfflineBanner, populateRegisteredEvents);
                renderRegistrationOptions();
            }
        }
        return;
    }

    eventSelect.innerHTML = `<option value="">Loading your registered events...</option>`;
    try {
        const res = await apiRequest("/api/registrations/my");
        myRegistrations = res.data || [];
        isOfflineDemo = false;
        renderRegistrationOptions();
    } catch (error) {
        if (error.status === 0) {
            isOfflineDemo = true;
            myRegistrations = PREVIEW_DATA.registrations;
            renderBackendOfflineBanner(submitOfflineBanner, populateRegisteredEvents);
            renderRegistrationOptions();
            return;
        }
        if (error.status === 401) {
            gpsTrackerSection?.classList.add("hidden");
            submitRunContent.classList.remove("submit-grid");
            renderUnauthorizedPanel(submitRunContent, "Your session has expired. Sign in to submit a run.");
            return;
        }
        showAlert(alertBox, "error", error.message);
    }
}

function renderRegistrationOptions() {
    if (!myRegistrations.length) {
        eventSelect.innerHTML = `<option value="">No event registrations found</option>`;
        showAlert(alertBox, "warn", "Register for an event first before submitting a run for leaderboard ranking.");
        submitBtn.disabled = true;
        return;
    }

    submitBtn.disabled = false;
    eventSelect.innerHTML = `<option value="">-- Choose a registered event --</option>` +
        myRegistrations.map((reg) =>
            `<option value="${escapeHtml(reg.eventId)}">${escapeHtml(reg.eventTitle)} (${escapeHtml(reg.selectedDistance)})</option>`
        ).join("");

    const paramEventId = new URLSearchParams(window.location.search).get("eventId");
    if (paramEventId) {
        eventSelect.value = paramEventId;
        syncRegisteredCategory();
    }
}

eventSelect?.addEventListener("change", syncRegisteredCategory);
dropzone?.addEventListener("click", () => fileInput.click());
dropzone?.addEventListener("keydown", (e) => {
    if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        fileInput.click();
    }
});
dropzone?.addEventListener("dragover", (e) => {
    e.preventDefault();
    dropzone.classList.add("is-dragover");
});
dropzone?.addEventListener("dragleave", () => dropzone.classList.remove("is-dragover"));
dropzone?.addEventListener("drop", (e) => {
    e.preventDefault();
    dropzone.classList.remove("is-dragover");
    handleSelectedFile(e.dataTransfer.files?.[0]);
});
fileInput?.addEventListener("change", () => handleSelectedFile(fileInput.files?.[0]));

[distanceInput, durationInput].forEach((el) => el?.addEventListener("input", updatePacePreview));

form?.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearAlert(alertBox);

    const eventId = eventSelect.value;
    const category = categorySelect.value;
    const distanceKm = Number(distanceInput.value);
    const duration = durationInput.value.trim();
    const runDate = dateInput.value;
    const notes = notesInput.value.trim();
    const todayIso = getLocalIsoDate();
    const hasGpsRoute = routePoints.length >= 2 && trackerState === "FINISHED";
    const trackingSource = hasGpsRoute
        ? (selectedFile ? "GPS_WITH_PROOF" : "GPS_TRACKER")
        : "SCREENSHOT_UPLOAD";

    let valid = true;
    if (!eventId) {
        setFieldError("runEventSelect", "Select one of your registered virtual events.");
        valid = false;
    } else setFieldError("runEventSelect", "");

    if (!category) {
        setFieldError("runCategorySelect", "Select your registered distance tier.");
        valid = false;
    } else setFieldError("runCategorySelect", "");

    if (!distanceKm || distanceKm < 0.5 || distanceKm > 250) {
        setFieldError("runDistanceKm", "Enter a valid distance between 0.5 and 250 km.");
        valid = false;
    } else setFieldError("runDistanceKm", "");

    const durationSeconds = parseDurationToSeconds(duration);
    if (!durationSeconds || durationSeconds <= 0) {
        setFieldError("runDuration", "Use HH:MM:SS format (e.g. 00:48:30).");
        valid = false;
    } else setFieldError("runDuration", "");

    if (!runDate || runDate > todayIso) {
        setFieldError("runDate", "Choose a valid run date not in the future.");
        valid = false;
    } else setFieldError("runDate", "");

    if (!selectedFile && trackingSource !== "GPS_TRACKER") {
        setFieldError("proofFileInput", "Please upload a proof screenshot (PNG/JPG/WEBP), or record a live GPS run.");
        valid = false;
    } else setFieldError("proofFileInput", "");

    if (!valid) return;

    if (isOfflineDemo) {
        showAlert(
            alertBox,
            "error",
            "Form validated, but Spring Boot backend (:8080) is offline. Start the backend and retry to submit."
        );
        return;
    }

    const formData = new FormData();
    formData.append("eventId", eventId);
    formData.append("category", category);
    formData.append("distanceKm", String(distanceKm));
    formData.append("durationSeconds", String(durationSeconds));
    formData.append("runDate", runDate);
    formData.append("notes", notes);
    formData.append("trackingSource", trackingSource);
    if (selectedFile) {
        formData.append("proofScreenshot", selectedFile);
    }
    if (startLocalIsoDateTime) formData.append("startTime", startLocalIsoDateTime);
    if (endLocalIsoDateTime) formData.append("endTime", endLocalIsoDateTime);
    const steps = getEffectiveSteps();
    if (steps > 0) {
        formData.append("estimatedSteps", String(steps));
        formData.append("stepSource", stepSource);
    }
    if (hasGpsRoute) {
        formData.append("estimatedCalories", String(Math.round(distanceKm * 62)));
        formData.append("gpsRouteJson", JSON.stringify(routePoints));
    }

    setButtonLoading(submitBtn, true, "Submitting Run...", "Submit Run for Verification");
    setProgress(35, "Validating & packaging run telemetry...");
    try {
        setProgress(70, "Sending telemetry to /api/runs...");
        await runService.submitRun(formData);
        setProgress(100, "Submission saved! Queued for admin review.");
        showAlert(alertBox, "success", "Run telemetry submitted and queued for administrator verification!");
        await loadPostRunCommunityRecommendations();
    } catch (error) {
        uploadProgressWrap.classList.add("hidden");
        if (error.status === 401) {
            submitRunContent.classList.remove("submit-grid");
            renderUnauthorizedPanel(submitRunContent, "Your session expired. Sign in to submit your run.");
            return;
        }
        showAlert(alertBox, "error", error.message);
    } finally {
        setButtonLoading(submitBtn, false, "Submitting Run...", "Submit Run for Verification");
    }
});

if (dateInput) {
    dateInput.max = getLocalIsoDate();
}
document.getElementById("submitPageEmergencyBtn")?.addEventListener("click", () => {
    openEmergencyModal({
        gpsRunId: activeGpsRunId || null
    });
});
initSharedLayout();
initMotionSensorStatus();
checkLocationPermission();
drawRouteOnCanvas(gpsRouteCanvas, []);
updateTrackerButtons();
updateTrackerDisplay();
populateRegisteredEvents();
