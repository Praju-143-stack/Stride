import { getAuthToken } from "../config.js";
import { eventService } from "../services/event-service.js";
import { gpsService } from "../services/gps-service.js";
import { runService } from "../services/run-service.js";
import { closeModal, escapeHtml, formatDate, initSharedLayout, openModal, setStatusBox } from "../ui/layout.js";
import { openEmergencyModal } from "../ui/emergency-modal.js";
import { drawRouteOnCanvas, haversineKm } from "../ui/route-map.js";

const trackerState = {
    runId: null,
    status: "IDLE", // IDLE, ACTIVE, PAUSED, FINISHED
    emergencyStatus: "NORMAL",
    points: [],
    syncedPointCount: 0,
    elapsedSeconds: 0,
    distanceKm: 0,
    currentPaceSecondsPerKm: null,
    steps: 0,
    stepSource: "UNAVAILABLE",
    calories: 0,
    lastAccuracy: null,
    timerHandle: null,
    syncHandle: null,
    watchId: null,
    motionHandler: null,
    lastStepTimestamp: 0,
    lastStepMag: 9.8,
    runsCache: []
};

function formatHms(totalSeconds) {
    const secs = Math.max(0, Math.floor(totalSeconds || 0));
    const h = String(Math.floor(secs / 3600)).padStart(2, "0");
    const m = String(Math.floor((secs % 3600) / 60)).padStart(2, "0");
    const s = String(secs % 60).padStart(2, "0");
    return `${h}:${m}:${s}`;
}

function formatPaceDisplay(secondsPerKm) {
    if (!secondsPerKm || !Number.isFinite(secondsPerKm) || secondsPerKm <= 0 || secondsPerKm > 3600) {
        return "--:-- /km";
    }
    const mins = Math.floor(secondsPerKm / 60);
    const secs = Math.round(secondsPerKm % 60);
    return `${mins}:${String(secs).padStart(2, "0")} /km`;
}

function computeRecentPaceSecondsPerKm(points) {
    if (!points || points.length < 2) return null;
    const recent = points.slice(-5);
    let dist = 0;
    for (let i = 1; i < recent.length; i++) {
        dist += haversineKm(recent[i - 1].lat, recent[i - 1].lng, recent[i].lat, recent[i].lng);
    }
    const dtSec = ((recent[recent.length - 1].ts || 0) - (recent[0].ts || 0)) / 1000;
    if (dist < 0.015 || dtSec < 3) return null;
    return dtSec / dist;
}

function updateLiveMetricsUi() {
    document.getElementById("rtDistanceVal").textContent = `${trackerState.distanceKm.toFixed(2)} km`;
    document.getElementById("rtDurationVal").textContent = formatHms(trackerState.elapsedSeconds);
    document.getElementById("rtCurrentPaceVal").textContent = formatPaceDisplay(trackerState.currentPaceSecondsPerKm);
    const avgPace = trackerState.distanceKm > 0.02
        ? trackerState.elapsedSeconds / trackerState.distanceKm
        : null;
    document.getElementById("rtAvgPaceVal").textContent = formatPaceDisplay(avgPace);
    document.getElementById("rtStepsVal").textContent = String(trackerState.steps);
    trackerState.calories = Math.round(trackerState.distanceKm * 62);
    document.getElementById("rtCaloriesVal").textContent = `${trackerState.calories} kcal`;

    document.getElementById("rtSessionBadge").textContent = trackerState.status;
    document.getElementById("rtStepSourceBadge").textContent = `Steps: ${trackerState.stepSource}`;
    document.getElementById("rtAccuracyBadge").textContent = trackerState.lastAccuracy
        ? `Accuracy: ±${Math.round(trackerState.lastAccuracy)}m (${trackerState.points.length} pts)`
        : `Points: ${trackerState.points.length}`;

    const emBadge = document.getElementById("trackerEmergencyStatusBadge");
    if (emBadge) {
        emBadge.textContent = trackerState.emergencyStatus;
        emBadge.className = `badge ${trackerState.emergencyStatus === "ASSISTANCE_REQUESTED" ? "badge-danger" : "badge-info"}`;
    }

    drawRouteOnCanvas(document.getElementById("rtRouteCanvas"), trackerState.points);
    updateControlButtons();
}

function updateControlButtons() {
    const s = trackerState.status;
    document.getElementById("rtStartBtn").classList.toggle("hidden", s !== "IDLE" && s !== "FINISHED");
    document.getElementById("rtPauseBtn").classList.toggle("hidden", s !== "ACTIVE");
    document.getElementById("rtResumeBtn").classList.toggle("hidden", s !== "PAUSED");
    document.getElementById("rtFinishBtn").classList.toggle("hidden", s !== "ACTIVE" && s !== "PAUSED");
    document.getElementById("rtDiscardBtn").classList.toggle("hidden", s !== "ACTIVE" && s !== "PAUSED");
}

function startTimers() {
    stopTimers();
    trackerState.timerHandle = setInterval(() => {
        if (trackerState.status === "ACTIVE") {
            trackerState.elapsedSeconds += 1;
            updateLiveMetricsUi();
        }
    }, 1000);
    trackerState.syncHandle = setInterval(async () => {
        if (trackerState.status === "ACTIVE" && trackerState.runId) {
            await syncIncrementalPoints();
        }
    }, 8000);
}

function stopTimers() {
    if (trackerState.timerHandle) {
        clearInterval(trackerState.timerHandle);
        trackerState.timerHandle = null;
    }
    if (trackerState.syncHandle) {
        clearInterval(trackerState.syncHandle);
        trackerState.syncHandle = null;
    }
}

function startStepSensor() {
    const manualRow = document.getElementById("rtManualStepRow");
    if (typeof window.DeviceMotionEvent === "undefined") {
        trackerState.stepSource = "UNAVAILABLE";
        manualRow.classList.remove("hidden");
        return;
    }
    manualRow.classList.remove("hidden");

    const attachListener = () => {
        trackerState.stepSource = "DEVICE_MOTION";
        trackerState.motionHandler = (event) => {
            if (trackerState.status !== "ACTIVE") return;
            const acc = event.accelerationIncludingGravity || event.acceleration;
            if (!acc) return;
            const mag = Math.sqrt((acc.x || 0) ** 2 + (acc.y || 0) ** 2 + (acc.z || 0) ** 2);
            const now = Date.now();
            if (Math.abs(mag - trackerState.lastStepMag) > 2.4 && (now - trackerState.lastStepTimestamp) > 280) {
                trackerState.steps += 1;
                trackerState.lastStepTimestamp = now;
            }
            trackerState.lastStepMag = mag;
        };
        window.addEventListener("devicemotion", trackerState.motionHandler);
    };

    if (typeof DeviceMotionEvent.requestPermission === "function") {
        DeviceMotionEvent.requestPermission()
            .then((perm) => {
                if (perm === "granted") {
                    attachListener();
                } else {
                    trackerState.stepSource = "UNAVAILABLE";
                }
                updateLiveMetricsUi();
            })
            .catch(() => {
                trackerState.stepSource = "UNAVAILABLE";
                updateLiveMetricsUi();
            });
    } else {
        attachListener();
    }
}

function stopSensors() {
    if (trackerState.watchId !== null && navigator.geolocation) {
        navigator.geolocation.clearWatch(trackerState.watchId);
        trackerState.watchId = null;
    }
    if (trackerState.motionHandler) {
        window.removeEventListener("devicemotion", trackerState.motionHandler);
        trackerState.motionHandler = null;
    }
}

function startGeolocationWatch() {
    const gpsBadge = document.getElementById("rtGpsStatusBadge");
    if (!navigator.geolocation) {
        gpsBadge.textContent = "GPS: Unavailable in browser";
        gpsBadge.className = "badge badge-danger";
        setStatusBox(
            document.getElementById("trackerStatusBox"),
            "Browser Geolocation is unavailable. Running duration and manual step entry remain active.",
            "info"
        );
        return;
    }

    gpsBadge.textContent = "GPS: Acquiring signal...";
    gpsBadge.className = "badge badge-warning";

    trackerState.watchId = navigator.geolocation.watchPosition(
        (pos) => {
            const { latitude, longitude, accuracy } = pos.coords;
            trackerState.lastAccuracy = accuracy;
            gpsBadge.textContent = accuracy <= 35 ? "GPS: Strong Signal" : "GPS: Low Signal";
            gpsBadge.className = `badge ${accuracy <= 35 ? "badge-success" : "badge-warning"}`;

            if (trackerState.status !== "ACTIVE") return;
            if (accuracy && accuracy > 120) return;

            const newPt = {
                lat: Number(latitude.toFixed(6)),
                lng: Number(longitude.toFixed(6)),
                ts: pos.timestamp || Date.now(),
                accuracy: Math.round(accuracy || 0)
            };

            const prev = trackerState.points[trackerState.points.length - 1];
            if (prev) {
                const segKm = haversineKm(prev.lat, prev.lng, newPt.lat, newPt.lng);
                const dtHours = Math.max(0.00027, (newPt.ts - prev.ts) / 3600000);
                if (segKm / dtHours > 45) return; // filter impossible jump
                if (segKm < 0.004 && trackerState.points.length > 0) return; // filter jitter
                trackerState.distanceKm += segKm;
            }
            trackerState.points.push(newPt);
            trackerState.currentPaceSecondsPerKm = computeRecentPaceSecondsPerKm(trackerState.points);
            updateLiveMetricsUi();
        },
        (err) => {
            gpsBadge.textContent = err.code === 1 ? "GPS: Permission Denied" : "GPS: Signal Error";
            gpsBadge.className = "badge badge-danger";
            setStatusBox(
                document.getElementById("trackerStatusBox"),
                `GPS Error (${err.message}). Enable location permission to trace route coordinates.`,
                "error"
            );
        },
        { enableHighAccuracy: true, maximumAge: 3000, timeout: 12000 }
    );
}

async function syncIncrementalPoints() {
    if (!trackerState.runId) return;
    const unsynced = trackerState.points.slice(trackerState.syncedPointCount);
    try {
        await gpsService.trackRun(trackerState.runId, {
            points: unsynced,
            elapsedSeconds: trackerState.elapsedSeconds,
            estimatedSteps: trackerState.steps,
            stepSource: trackerState.stepSource
        });
        trackerState.syncedPointCount = trackerState.points.length;
    } catch {
        // Keep local buffer so next sync or Finish retries
    }
}

async function handleStartRun() {
    if (!getAuthToken()) {
        window.location.href = "login.html";
        return;
    }
    const statusBox = document.getElementById("trackerStatusBox");
    setStatusBox(statusBox, "", "info");
    document.getElementById("rtFinishChoicePanel").classList.add("hidden");

    const eventVal = document.getElementById("rtEventSelect").value;
    const eventId = eventVal ? Number(eventVal) : null;
    const category = document.getElementById("rtCategorySelect").value;

    try {
        const created = await gpsService.startRun({ eventId, category });
        trackerState.runId = created.id;
        trackerState.status = "ACTIVE";
        trackerState.emergencyStatus = created.emergencyStatus || "NORMAL";
        trackerState.points = [];
        trackerState.syncedPointCount = 0;
        trackerState.elapsedSeconds = 0;
        trackerState.distanceKm = 0;
        trackerState.currentPaceSecondsPerKm = null;
        trackerState.steps = 0;
        trackerState.calories = 0;

        startTimers();
        startStepSensor();
        startGeolocationWatch();
        updateLiveMetricsUi();
        setStatusBox(statusBox, `Live GPS Run #${created.id} started.`, "success");
    } catch (err) {
        setStatusBox(statusBox, err.message || "Could not start live GPS run.", "error");
    }
}

async function handlePauseRun() {
    if (!trackerState.runId) return;
    trackerState.status = "PAUSED";
    updateLiveMetricsUi();
    try {
        await syncIncrementalPoints();
        await gpsService.updateStatus(trackerState.runId, {
            status: "PAUSED",
            elapsedSeconds: trackerState.elapsedSeconds,
            estimatedSteps: trackerState.steps,
            stepSource: trackerState.stepSource
        });
    } catch (err) {
        setStatusBox(document.getElementById("trackerStatusBox"), err.message, "error");
    }
}

async function handleResumeRun() {
    if (!trackerState.runId) return;
    trackerState.status = "ACTIVE";
    updateLiveMetricsUi();
    try {
        await gpsService.updateStatus(trackerState.runId, {
            status: "ACTIVE",
            elapsedSeconds: trackerState.elapsedSeconds,
            estimatedSteps: trackerState.steps,
            stepSource: trackerState.stepSource
        });
    } catch (err) {
        setStatusBox(document.getElementById("trackerStatusBox"), err.message, "error");
    }
}

async function handleFinishRun(submitToEvent = false) {
    if (!trackerState.runId) return;
    const eventVal = document.getElementById("rtEventSelect").value;
    const eventId = eventVal ? Number(eventVal) : null;
    const category = document.getElementById("rtCategorySelect").value;

    stopTimers();
    stopSensors();

    try {
        const unsynced = trackerState.points.slice(trackerState.syncedPointCount);
        const finished = await gpsService.finishRun(trackerState.runId, {
            eventId,
            category,
            elapsedSeconds: Math.max(1, trackerState.elapsedSeconds),
            estimatedSteps: trackerState.steps,
            stepSource: trackerState.stepSource,
            estimatedCalories: trackerState.calories,
            submitToEvent,
            notes: "Recorded via StridePulse RunSafe Tracker",
            points: unsynced
        });
        trackerState.status = "FINISHED";
        trackerState.distanceKm = Number(finished.distanceKm || trackerState.distanceKm);
        updateLiveMetricsUi();

        const panel = document.getElementById("rtFinishChoicePanel");
        panel.classList.remove("hidden");
        document.getElementById("rtFinishSummaryText").textContent =
            `Saved GPS Run #${finished.id}: ${finished.distanceKm} km in ${finished.durationFormatted} (Pace ${finished.averagePace || "--"}, ${finished.estimatedSteps} steps).`;

        const submitNowBtn = document.getElementById("rtSubmitEventNowBtn");
        submitNowBtn.classList.toggle("hidden", !eventId || Boolean(finished.submissionId));
        submitNowBtn.onclick = () => {
            window.location.href = `submit-run.html?gpsRunId=${finished.id}`;
        };

        setStatusBox(
            document.getElementById("trackerStatusBox"),
            submitToEvent ? "Run finished and submitted to event for admin verification!" : "GPS run finished and saved to history.",
            "success"
        );
        await loadHistory();
    } catch (err) {
        setStatusBox(document.getElementById("trackerStatusBox"), err.message || "Could not finish run.", "error");
    }
}

async function handleConfirmedDiscard() {
    if (!trackerState.runId) return;
    stopTimers();
    stopSensors();
    try {
        await gpsService.discardRun(trackerState.runId);
        trackerState.status = "IDLE";
        trackerState.runId = null;
        trackerState.points = [];
        trackerState.distanceKm = 0;
        trackerState.elapsedSeconds = 0;
        trackerState.steps = 0;
        trackerState.emergencyStatus = "NORMAL";
        closeModal("discardRunModal");
        updateLiveMetricsUi();
        setStatusBox(document.getElementById("trackerStatusBox"), "Active GPS run discarded.", "info");
        await loadHistory();
    } catch (err) {
        closeModal("discardRunModal");
        setStatusBox(document.getElementById("trackerStatusBox"), err.message || "Could not discard run.", "error");
    }
}

async function loadDropdownOptions() {
    const select = document.getElementById("rtEventSelect");
    try {
        const [events, regs] = await Promise.all([
            eventService.listEvents(),
            getAuthToken() ? runService.listMyRegistrations().catch(() => []) : Promise.resolve([])
        ]);
        const registeredIds = new Set((regs || []).map((r) => r.eventId));
        const available = (events || []).filter((e) => registeredIds.has(e.id));
        const list = available.length ? available : (events || []).slice(0, 6);
        list.forEach((ev) => {
            const opt = document.createElement("option");
            opt.value = ev.id;
            opt.textContent = `${ev.eventName} (${ev.distanceOptions || "Open"})${registeredIds.has(ev.id) ? " ✓ Registered" : ""}`;
            select.appendChild(opt);
        });
    } catch {
        // Optional dropdown
    }
}

async function loadHistory() {
    const tbody = document.getElementById("rtHistoryTbody");
    if (!getAuthToken()) {
        tbody.innerHTML = `<tr><td colspan="9" class="empty-state"><a href="login.html">Log in</a> to view and record GPS runs.</td></tr>`;
        return;
    }
    try {
        const runs = await gpsService.listMyRuns();
        trackerState.runsCache = runs || [];
        if (!runs.length) {
            tbody.innerHTML = `<tr><td colspan="9" class="empty-state">No GPS runs recorded yet. Click Start Run above!</td></tr>`;
            return;
        }

        tbody.innerHTML = runs.map((r) => `
            <tr>
                <td>${escapeHtml(formatDate(r.runDate))}</td>
                <td>${escapeHtml(r.eventTitle || "Free Run")} <small class="text-muted">${escapeHtml(r.category || "")}</small></td>
                <td><strong>${Number(r.distanceKm || 0).toFixed(2)} km</strong></td>
                <td><code>${escapeHtml(r.durationFormatted || "00:00:00")}</code></td>
                <td><code>${escapeHtml(r.averagePace || "--")}</code></td>
                <td>${r.estimatedSteps ?? 0} <small class="text-muted">(${escapeHtml(r.stepSource || "N/A")})</small></td>
                <td><span class="badge ${r.status === "FINISHED" ? "badge-success" : r.status === "DISCARDED" ? "badge-danger" : "badge-warning"}">${escapeHtml(r.status)}</span></td>
                <td><span class="badge ${r.emergencyStatus === "ASSISTANCE_REQUESTED" ? "badge-danger" : "badge-info"}">${escapeHtml(r.emergencyStatus || "NORMAL")}</span></td>
                <td>
                    <button type="button" class="btn btn-sm btn-outline" data-view-gps="${r.id}">Details &amp; Route</button>
                </td>
            </tr>
        `).join("");

        tbody.querySelectorAll("[data-view-gps]").forEach((btn) => {
            btn.addEventListener("click", () => openRunDetailModal(Number(btn.dataset.viewGps)));
        });
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="9" class="empty-state">${escapeHtml(err.message || "Could not load GPS runs.")}</td></tr>`;
    }
}

function openRunDetailModal(runId) {
    const run = trackerState.runsCache.find((x) => x.id === runId);
    if (!run) return;
    let pts = [];
    try {
        pts = run.routePointsJson ? JSON.parse(run.routePointsJson) : [];
    } catch {
        pts = [];
    }

    document.getElementById("rtDetailHeading").textContent = `GPS Run #${run.id} — ${run.eventTitle || "Free Run"}`;
    document.getElementById("rtDetailBody").innerHTML = `
        <div class="gps-metrics-grid">
            <div class="gps-metric-tile"><span>Distance</span><strong>${Number(run.distanceKm || 0).toFixed(2)} km</strong></div>
            <div class="gps-metric-tile"><span>Duration</span><strong>${escapeHtml(run.durationFormatted)}</strong></div>
            <div class="gps-metric-tile"><span>Average Pace</span><strong>${escapeHtml(run.averagePace || "--")}</strong></div>
            <div class="gps-metric-tile"><span>Steps</span><strong>${run.estimatedSteps ?? 0}</strong></div>
            <div class="gps-metric-tile"><span>Calories</span><strong>${run.estimatedCalories ?? 0} kcal</strong></div>
            <div class="gps-metric-tile"><span>Emergency Status</span><strong>${escapeHtml(run.emergencyStatus || "NORMAL")}</strong></div>
        </div>
    `;
    openModal("rtDetailModal");
    setTimeout(() => drawRouteOnCanvas(document.getElementById("rtDetailCanvas"), pts), 50);

    document.getElementById("rtDetailEmergencyBtn").onclick = () => {
        closeModal("rtDetailModal");
        openEmergencyModal({
            gpsRunId: run.id,
            onEmergencyStatusChanged: () => loadHistory()
        });
    };
}

function triggerEmergencyForTracker() {
    const latestPt = trackerState.points[trackerState.points.length - 1] || null;
    openEmergencyModal({
        gpsRunId: trackerState.runId,
        currentLocation: latestPt ? { lat: latestPt.lat, lng: latestPt.lng, accuracy: latestPt.accuracy || 20 } : null,
        onEmergencyStatusChanged: (newStatus) => {
            trackerState.emergencyStatus = newStatus;
            updateLiveMetricsUi();
            loadHistory();
        }
    });
}

document.addEventListener("DOMContentLoaded", async () => {
    initSharedLayout();

    document.getElementById("rtStartBtn")?.addEventListener("click", handleStartRun);
    document.getElementById("rtPauseBtn")?.addEventListener("click", handlePauseRun);
    document.getElementById("rtResumeBtn")?.addEventListener("click", handleResumeRun);
    document.getElementById("rtFinishBtn")?.addEventListener("click", () => handleFinishRun(false));
    document.getElementById("rtDiscardBtn")?.addEventListener("click", () => openModal("discardRunModal"));
    document.getElementById("closeDiscardModalBtn")?.addEventListener("click", () => closeModal("discardRunModal"));
    document.getElementById("cancelDiscardBtn")?.addEventListener("click", () => closeModal("discardRunModal"));
    document.getElementById("confirmDiscardBtn")?.addEventListener("click", handleConfirmedDiscard);

    document.getElementById("rtApplyManualStepsBtn")?.addEventListener("click", () => {
        const val = Number(document.getElementById("rtManualStepsInput").value);
        if (!Number.isFinite(val) || val < 0) return;
        trackerState.steps = Math.round(val);
        trackerState.stepSource = "MANUAL_FALLBACK";
        updateLiveMetricsUi();
    });

    document.getElementById("trackerHeaderEmergencyBtn")?.addEventListener("click", triggerEmergencyForTracker);
    document.getElementById("trackerBannerEmergencyBtn")?.addEventListener("click", triggerEmergencyForTracker);
    document.getElementById("rtActiveEmergencyBtn")?.addEventListener("click", triggerEmergencyForTracker);
    document.getElementById("rtRefreshHistoryBtn")?.addEventListener("click", loadHistory);
    document.getElementById("closeRtDetailBtn")?.addEventListener("click", () => closeModal("rtDetailModal"));
    document.getElementById("rtDetailCloseFooterBtn")?.addEventListener("click", () => closeModal("rtDetailModal"));

    updateLiveMetricsUi();
    await loadDropdownOptions();
    await loadHistory();
});
