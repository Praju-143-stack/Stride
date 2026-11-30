import { getAuthToken, resolveBackendAssetUrl } from "../config.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { certificateService } from "../services/certificate-service.js";
import { communityService } from "../services/community-service.js";
import { leaderboardService } from "../services/leaderboard-service.js";
import { runService } from "../services/run-service.js";
import { animateCounter, initScrollReveals } from "../ui/animations.js";
import { openEmergencyModal } from "../ui/emergency-modal.js";
import { drawRouteOnCanvas } from "../ui/route-map.js";
import {
    clearAlert,
    closeModal,
    escapeHtml,
    getInitials,
    getLocalIsoDate,
    initSharedLayout,
    openModal,
    renderBackendOfflineBanner,
    renderUnauthorizedPanel,
    showAlert,
    statusBadgeClass
} from "../ui/layout.js";

const dashboardContent = document.getElementById("dashboardContent");
const offlineBannerHost = document.getElementById("dashboardOfflineBanner");
const dashboardAlert = document.getElementById("dashboardAlert");
const runnerGreeting = document.getElementById("runnerGreeting");
const runnerProfileMeta = document.getElementById("runnerProfileMeta");

const statApprovedKm = document.getElementById("statApprovedKm");
const statDistanceMeta = document.getElementById("statDistanceMeta");
const statTotalTime = document.getElementById("statTotalTime");
const statApprovedCount = document.getElementById("statApprovedCount");
const statStreakDays = document.getElementById("statStreakDays");

const weeklyDistanceChart = document.getElementById("weeklyDistanceChart");
const weeklyChartTotalBadge = document.getElementById("weeklyChartTotalBadge");
const goalProgressText = document.getElementById("goalProgressText");
const goalProgressBar = document.getElementById("goalProgressBar");
const pbLongestRun = document.getElementById("pbLongestRun");
const pbFastestPace = document.getElementById("pbFastestPace");
const profileSummaryText = document.getElementById("profileSummaryText");
const runnerRoleBadge = document.getElementById("runnerRoleBadge");

const enrolledEventsList = document.getElementById("enrolledEventsList");
const achievementBadgesGrid = document.getElementById("achievementBadgesGrid");
const badgesCountLabel = document.getElementById("badgesCountLabel");
const dashboardLeaderboardPreview = document.getElementById("dashboardLeaderboardPreview");
const historyStatusFilter = document.getElementById("historyStatusFilter");
const runHistoryTableBody = document.getElementById("runHistoryTableBody");

const proofModal = document.getElementById("proofPreviewModal");
const proofModalImg = document.getElementById("proofModalImg");
const proofModalRouteWrap = document.getElementById("proofModalRouteWrap");
const proofModalRouteCanvas = document.getElementById("proofModalRouteCanvas");
const proofModalNote = document.getElementById("proofModalNote");
const closeProofModalBtn = document.getElementById("closeProofModalBtn");

const commStatJoined = document.getElementById("commStatJoined");
const commStatUpcoming = document.getElementById("commStatUpcoming");
const commStatTrees = document.getElementById("commStatTrees");
const commStatCleanups = document.getElementById("commStatCleanups");
const communityHistoryBody = document.getElementById("communityHistoryBody");

const certModal = document.getElementById("certificateModal");
const certRunnerName = document.getElementById("certRunnerName");
const certEventName = document.getElementById("certEventName");
const certDistance = document.getElementById("certDistance");
const certDuration = document.getElementById("certDuration");
const certDate = document.getElementById("certDate");
const certCode = document.getElementById("certCode");
const closeCertModalBtn = document.getElementById("closeCertModalBtn");
const closeCertFooterBtn = document.getElementById("closeCertFooterBtn");
const printCertBtn = document.getElementById("printCertBtn");
const downloadCertPdfBtn = document.getElementById("downloadCertPdfBtn");

let cachedOverview = null;
let activeCertificateCode = null;
let isDemoDashboard = false;

function formatDurationSeconds(totalSeconds) {
    const safe = Math.max(0, Math.round(totalSeconds));
    const h = Math.floor(safe / 3600);
    const m = Math.floor((safe % 3600) / 60);
    const s = safe % 60;
    return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
}

function computeWeeklySeries(runs, demoWeekly) {
    if (demoWeekly?.length) return demoWeekly;

    const days = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
    const result = [];
    const today = new Date();
    for (let i = 6; i >= 0; i--) {
        const d = new Date(today);
        d.setDate(today.getDate() - i);
        const iso = getLocalIsoDate(d);
        const km = runs
            .filter((r) => r.status !== "REJECTED" && r.runDate === iso)
            .reduce((sum, r) => sum + Number(r.distanceKm || 0), 0);
        result.push({ day: days[d.getDay()], km: Number(km.toFixed(2)) });
    }
    return result;
}

function computeStreakDays(runs, demoStreak) {
    if (typeof demoStreak === "number") return demoStreak;
    const validDates = Array.from(
        new Set(runs.filter((r) => r.status !== "REJECTED").map((r) => r.runDate))
    ).sort().reverse();
    if (!validDates.length) return 0;

    let streak = 1;
    for (let i = 1; i < validDates.length; i++) {
        const prev = new Date(validDates[i - 1]);
        const curr = new Date(validDates[i]);
        const diffDays = Math.round((prev - curr) / (1000 * 60 * 60 * 24));
        if (diffDays === 1) streak++;
        else break;
    }
    return streak;
}

function renderWeeklyChart(weekly) {
    const maxKm = Math.max(10, ...weekly.map((d) => d.km));
    const totalWeekKm = weekly.reduce((sum, d) => sum + d.km, 0);
    weeklyChartTotalBadge.textContent = `${totalWeekKm.toFixed(1)} km this week`;

    weeklyDistanceChart.innerHTML = weekly.map((item, idx) => {
        const scale = Math.max(0, Math.min(1, item.km / maxKm));
        return `
            <div class="chart-col" title="${escapeHtml(item.day)}: ${item.km.toFixed(2)} km">
                <span class="chart-bar-val">${item.km > 0 ? item.km.toFixed(1) : "0"}</span>
                <div class="chart-bar-track">
                    <div class="chart-bar-fill ${idx % 2 === 1 ? "is-blue" : ""}" style="--bar-delay: ${idx * 65}ms;" data-bar-scale="${scale.toFixed(3)}"></div>
                </div>
                <span class="chart-day">${escapeHtml(item.day)}</span>
            </div>
        `;
    }).join("");

    const activateBars = () => {
        weeklyDistanceChart.querySelectorAll("[data-bar-scale]").forEach((bar) => {
            bar.style.transform = `scaleY(${bar.dataset.barScale})`;
        });
    };

    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches ?? false;
    if (reduced || !("IntersectionObserver" in window)) {
        activateBars();
    } else {
        const observer = new IntersectionObserver((entries) => {
            if (entries[0]?.isIntersecting) {
                observer.disconnect();
                activateBars();
            }
        }, { threshold: 0.2 });
        observer.observe(weeklyDistanceChart);
    }
}

function renderAchievementBadges(approvedRuns, totalKm, streakDays) {
    const badges = [
        {
            name: "First Verified Finish",
            desc: "Complete 1 approved run",
            unlocked: approvedRuns.length >= 1
        },
        {
            name: "10K Challenger",
            desc: "Approve a >= 10 km run",
            unlocked: approvedRuns.some((r) => Number(r.distanceKm) >= 10)
        },
        {
            name: "50 km Milestone",
            desc: "Log 50+ verified km",
            unlocked: totalKm >= 50
        },
        {
            name: "Consistency Streak",
            desc: "3+ active streak days",
            unlocked: streakDays >= 3
        }
    ];

    const unlockedCount = badges.filter((b) => b.unlocked).length;
    badgesCountLabel.textContent = `${unlockedCount} / ${badges.length}`;

    achievementBadgesGrid.innerHTML = badges.map((b) => `
        <div class="achievement-tile ${b.unlocked ? "is-unlocked" : ""}">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:0.4rem;">
                <strong style="font-size:0.86rem;">${escapeHtml(b.name)}</strong>
                <span class="badge ${b.unlocked ? "badge-approved" : "badge-info"}">
                    ${b.unlocked ? "Unlocked" : "Locked"}
                </span>
            </div>
            <p class="section-sub" style="font-size:0.78rem; margin-top:0.25rem;">${escapeHtml(b.desc)}</p>
        </div>
    `).join("");
}

function renderLeaderboardPreview(entries) {
    const top3 = (entries || []).slice(0, 3);
    if (!top3.length) {
        dashboardLeaderboardPreview.innerHTML = `<p class="section-sub" style="grid-column: 1 / -1;">No verified leaderboard entries yet.</p>`;
        return;
    }

    dashboardLeaderboardPreview.innerHTML = top3.map((entry, idx) => `
        <article class="podium-card ${idx === 0 ? "is-first" : ""}">
            <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom: 0.7rem;">
                <span class="rank-circle">#${idx + 1}</span>
                <span class="avatar-circle">${escapeHtml(getInitials(entry.runnerName))}</span>
            </div>
            <h3 style="margin:0 0 0.2rem;">${escapeHtml(entry.runnerName)}</h3>
            <p class="section-sub" style="font-size:0.82rem; margin-bottom:0.75rem;">${escapeHtml(entry.eventTitle)}</p>
            <div style="display:flex; justify-content:space-between; font-size:0.85rem;">
                <span><strong>${escapeHtml(entry.category)}</strong> (${Number(entry.distanceKm).toFixed(2)} km)</span>
                <strong class="mono" style="color: var(--accent-orange);">${escapeHtml(entry.duration)}</strong>
            </div>
        </article>
    `).join("");
}

function renderRunHistory() {
    if (!cachedOverview) return;
    const filterStatus = historyStatusFilter.value;
    const runs = (cachedOverview.runs || []).filter(
        (r) => !filterStatus || r.status === filterStatus
    );

    if (!runs.length) {
        runHistoryTableBody.innerHTML = `
            <tr>
                <td colspan="9" style="text-align:center; color: var(--text-secondary); padding: 1.5rem;">
                    No run submissions found. <a href="submit-run.html" style="color: var(--accent-orange);">Submit or track your first run</a>.
                </td>
            </tr>
        `;
        return;
    }

    runHistoryTableBody.innerHTML = runs.map((run) => {
        const telemetryParts = [];
        if (run.estimatedSteps > 0) telemetryParts.push(`${run.estimatedSteps.toLocaleString()} steps`);
        if (run.estimatedCalories > 0) telemetryParts.push(`${run.estimatedCalories} kcal`);
        const sourceLabel = run.trackingSource === "GPS_TRACKER"
            ? "GPS"
            : run.trackingSource === "GPS_WITH_PROOF"
                ? "GPS + Proof"
                : "Screenshot";
        return `
        <tr>
            <td class="mono">${escapeHtml(run.runDate)}</td>
            <td><strong>${escapeHtml(run.eventTitle)}</strong></td>
            <td><span class="distance-chip">${escapeHtml(run.category)}</span></td>
            <td class="mono">${Number(run.distanceKm).toFixed(2)} km</td>
            <td class="mono">${escapeHtml(run.duration)}</td>
            <td class="mono">${escapeHtml(run.pace || "—")}</td>
            <td>
                <span class="badge badge-info">${escapeHtml(sourceLabel)}</span>
                ${telemetryParts.length ? `<div class="section-sub" style="font-size:0.75rem; margin-top:0.2rem;">${escapeHtml(telemetryParts.join(" · "))}</div>` : ""}
            </td>
            <td><span class="badge ${statusBadgeClass(run.status)}">${escapeHtml(run.status)}</span></td>
            <td>
                <div style="display:flex; gap:0.45rem; flex-wrap:wrap;">
                    <button type="button" class="btn btn-sm btn-outline" data-view-proof="${escapeHtml(run.id)}">${run.gpsRouteJson ? "Proof / Route" : "Proof"}</button>
                    ${
                        run.status === "APPROVED" && run.certificateCode
                            ? `<button type="button" class="btn btn-sm btn-primary" data-view-cert="${escapeHtml(run.certificateCode)}">Certificate</button>`
                            : ""
                    }
                </div>
            </td>
        </tr>
    `;
    }).join("");

    runHistoryTableBody.querySelectorAll("[data-view-proof]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const run = cachedOverview.runs.find((r) => String(r.id) === btn.dataset.viewProof);
            if (!run) return;
            if (run.proofUrl) {
                proofModalImg.src = resolveBackendAssetUrl(run.proofUrl);
                proofModalImg.classList.remove("hidden");
            } else {
                proofModalImg.classList.add("hidden");
            }
            let routePts = [];
            if (run.gpsRouteJson) {
                try { routePts = JSON.parse(run.gpsRouteJson); } catch { routePts = []; }
            }
            if (routePts.length) {
                proofModalRouteWrap?.classList.remove("hidden");
                openModal(proofModal);
                drawRouteOnCanvas(proofModalRouteCanvas, routePts);
            } else {
                proofModalRouteWrap?.classList.add("hidden");
                openModal(proofModal);
            }
            const extra = [
                run.trackingSource ? `Source: ${run.trackingSource}` : "",
                run.estimatedSteps ? `Steps: ${run.estimatedSteps} (${run.stepSource || "est."})` : "",
                run.estimatedCalories ? `Calories: ${run.estimatedCalories} kcal` : ""
            ].filter(Boolean).join(" · ");
            proofModalNote.textContent = `${run.reviewNote || "No reviewer note provided."}${extra ? ` | ${extra}` : ""}`;
        });
    });

    runHistoryTableBody.querySelectorAll("[data-view-cert]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const code = btn.dataset.viewCert;
            if (isDemoDashboard) {
                const demoCert = PREVIEW_DATA.certificates.find((c) => c.certificateNumber === code) || PREVIEW_DATA.certificates[0];
                openCertModal(demoCert);
                return;
            }
            btn.disabled = true;
            btn.textContent = "Loading...";
            try {
                const cert = await certificateService.getCertificateByNumber(code);
                openCertModal(cert);
            } catch (error) {
                showAlert(dashboardAlert, "error", error.message);
            } finally {
                btn.disabled = false;
                btn.textContent = "Certificate";
            }
        });
    });
}

function openCertModal(cert) {
    activeCertificateCode = cert.certificateNumber;
    certRunnerName.textContent = cert.participantName;
    certEventName.textContent = `${cert.eventTitle} (${cert.category})`;
    certDistance.textContent = `${Number(cert.distanceKm).toFixed(2)} km`;
    certDuration.textContent = cert.officialDuration;
    certDate.textContent = cert.runDate || cert.completionDate;
    certCode.textContent = cert.certificateNumber;
    downloadCertPdfBtn.disabled = isDemoDashboard;
    downloadCertPdfBtn.title = isDemoDashboard ? "Start Spring Boot backend to generate live PDFs" : "";
    openModal(certModal);
}

function renderDashboard(data, leaderboardEntries) {
    cachedOverview = data;
    const participant = data.participant || {};
    const registrations = data.registrations || [];
    const runs = data.runs || [];

    runnerGreeting.textContent = `Welcome, ${participant.fullName || "Athlete"}`;
    runnerProfileMeta.textContent = `${participant.city || "Virtual Runner"} · Member since ${participant.joinedDate || "2026"}`;
    profileSummaryText.textContent = `${participant.email || "—"} (${participant.city || "Global"})`;
    runnerRoleBadge.textContent = isDemoDashboard ? "DEMO DATA" : (participant.role || "PARTICIPANT");
    runnerRoleBadge.className = `badge ${isDemoDashboard ? "badge-demo" : "badge-info"}`;

    const approvedRuns = runs.filter((r) => r.status === "APPROVED");
    const approvedKm = approvedRuns.reduce((sum, r) => sum + Number(r.distanceKm || 0), 0);
    const totalDurationSeconds = approvedRuns.reduce((sum, r) => sum + Number(r.durationSeconds || 0), 0);
    const streakDays = computeStreakDays(runs, participant.streakDays);

    statDistanceMeta.textContent = isDemoDashboard ? "DEMO DATA preview" : "Verified runs only";
    animateCounter(statApprovedKm, approvedKm, { decimals: 2, suffix: " km" });
    statTotalTime.textContent = formatDurationSeconds(totalDurationSeconds);
    animateCounter(statApprovedCount, approvedRuns.length);
    animateCounter(statStreakDays, streakDays, { suffix: streakDays === 1 ? " day" : " days" });

    // Goal progress (50 km target) using GPU scaleX
    const goalScale = Math.min(1, Math.max(0, approvedKm / 50));
    goalProgressText.textContent = `${approvedKm.toFixed(1)} / 50 km`;
    window.setTimeout(() => {
        goalProgressBar.style.transform = `scaleX(${goalScale.toFixed(3)})`;
    }, 140);

    // Personal bests
    if (approvedRuns.length) {
        const longest = Math.max(...approvedRuns.map((r) => Number(r.distanceKm || 0)));
        pbLongestRun.textContent = `${longest.toFixed(2)} km`;

        const bestPaceRun = [...approvedRuns].sort(
            (a, b) => (a.durationSeconds / Number(a.distanceKm)) - (b.durationSeconds / Number(b.distanceKm))
        )[0];
        pbFastestPace.textContent = bestPaceRun?.pace || "—";
    } else {
        pbLongestRun.textContent = "—";
        pbFastestPace.textContent = "—";
    }

    renderWeeklyChart(computeWeeklySeries(runs, participant.weeklyDistances));
    renderAchievementBadges(approvedRuns, approvedKm, streakDays);
    renderLeaderboardPreview(leaderboardEntries);

    if (!registrations.length) {
        enrolledEventsList.innerHTML = `<p class="section-sub">No active event registrations yet. <a href="events.html" style="color:var(--accent-orange);">Browse events</a>.</p>`;
    } else {
        enrolledEventsList.innerHTML = registrations.map((reg) => `
            <div class="enrolled-item">
                <div>
                    <strong>${escapeHtml(reg.eventTitle)}</strong>
                    <div class="section-sub" style="font-size:0.82rem;">
                        Target: <strong>${escapeHtml(reg.selectedDistance)}</strong> · Window: ${escapeHtml(reg.eventWindow || "Active")}
                    </div>
                </div>
                <a href="submit-run.html?eventId=${encodeURIComponent(reg.eventId)}&distance=${encodeURIComponent(reg.selectedDistance)}" class="btn btn-sm btn-primary">
                    Submit Run
                </a>
            </div>
        `).join("");
    }

    renderRunHistory();
    initScrollReveals(dashboardContent);
}

function renderCommunitySection(summary) {
    if (!communityHistoryBody) return;
    const data = summary || {
        activitiesJoined: 0,
        upcomingActivities: 0,
        verifiedTreesPlanted: 0,
        verifiedCleanupsCompleted: 0,
        registrations: []
    };

    if (commStatJoined) commStatJoined.textContent = String(data.activitiesJoined ?? 0);
    if (commStatUpcoming) commStatUpcoming.textContent = String(data.upcomingActivities ?? 0);
    if (commStatTrees) commStatTrees.textContent = String(data.verifiedTreesPlanted ?? 0);
    if (commStatCleanups) commStatCleanups.textContent = String(data.verifiedCleanupsCompleted ?? 0);

    const regs = data.registrations || [];
    if (!regs.length) {
        communityHistoryBody.innerHTML = `
            <tr>
                <td colspan="6" style="text-align:center; color: var(--text-secondary); padding: 1.25rem;">
                    No community activities joined yet. <a href="community.html" style="color: #86EFAC;">Explore Plantation &amp; Cleanup Drives</a>.
                </td>
            </tr>
        `;
        return;
    }

    communityHistoryBody.innerHTML = regs.map((r) => {
        const impactParts = [];
        if (r.verifiedTreesPlanted > 0) impactParts.push(`${r.verifiedTreesPlanted} trees planted`);
        if (r.verifiedCleanupCompleted) impactParts.push("Cleanup verified");
        const canCancel = r.status === "REGISTERED" && r.activityStatus !== "COMPLETED";
        return `
            <tr>
                <td><strong>${escapeHtml(r.activityTitle)}</strong></td>
                <td><span class="badge badge-eco">${escapeHtml(r.categoryName)}</span></td>
                <td class="mono">${escapeHtml(r.activityDate)}<br><span class="section-sub" style="font-size:0.75rem;">${escapeHtml(r.location)}</span></td>
                <td><span class="badge ${r.status === "ATTENDED" ? "badge-approved" : r.status === "CANCELLED" ? "badge-rejected" : "badge-info"}">${escapeHtml(r.status)}</span></td>
                <td>${impactParts.length ? `<span class="badge badge-eco">${escapeHtml(impactParts.join(" · "))}</span>` : `<span class="section-sub" style="font-size:0.8rem;">Pending organizer verification</span>`}</td>
                <td>
                    ${canCancel ? `<button type="button" class="btn btn-sm btn-danger" data-cancel-comm="${escapeHtml(r.activityId)}">Cancel</button>` : "—"}
                </td>
            </tr>
        `;
    }).join("");

    communityHistoryBody.querySelectorAll("[data-cancel-comm]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            btn.disabled = true;
            try {
                await communityService.cancel(Number(btn.dataset.cancelComm));
                showAlert(dashboardAlert, "warn", "Community activity registration cancelled.");
                await loadDashboard();
            } catch (error) {
                showAlert(dashboardAlert, "error", error.message);
                btn.disabled = false;
            }
        });
    });
}

async function loadDashboard() {
    clearAlert(dashboardAlert);
    offlineBannerHost.classList.add("hidden");

    if (!getAuthToken()) {
        // Attempt health check to distinguish offline backend vs signed-out user
        try {
            await leaderboardService.getVerifiedLeaderboard();
            runnerGreeting.textContent = "Participant Dashboard";
            runnerProfileMeta.textContent = "Sign in to load your verified telemetry.";
            renderUnauthorizedPanel(dashboardContent, "Sign in to view your registered events, running stats, and certificates.");
        } catch (err) {
            if (err.status === 0) {
                isDemoDashboard = true;
                renderBackendOfflineBanner(offlineBannerHost, loadDashboard);
                renderDashboard(
                    {
                        participant: PREVIEW_DATA.participant,
                        registrations: PREVIEW_DATA.registrations,
                        runs: PREVIEW_DATA.participantRuns
                    },
                    PREVIEW_DATA.leaderboard
                );
            }
        }
        return;
    }

    enrolledEventsList.innerHTML = `<div class="skeleton skeleton-line"></div><div class="skeleton skeleton-line"></div>`;
    runHistoryTableBody.innerHTML = `<tr><td colspan="8" style="text-align:center; padding:1.25rem;">Loading run history...</td></tr>`;

    try {
        const [overview, board, commSummary] = await Promise.all([
            runService.getParticipantOverview(),
            leaderboardService.getVerifiedLeaderboard(),
            communityService.getMySummary().catch(() => null)
        ]);
        isDemoDashboard = false;
        renderDashboard(overview, board?.entries || []);
        renderCommunitySection(commSummary);
    } catch (error) {
        if (error.status === 0) {
            isDemoDashboard = true;
            renderBackendOfflineBanner(offlineBannerHost, loadDashboard);
            renderDashboard(
                {
                    participant: PREVIEW_DATA.participant,
                    registrations: PREVIEW_DATA.registrations,
                    runs: PREVIEW_DATA.participantRuns
                },
                PREVIEW_DATA.leaderboard
            );
            return;
        }
        if (error.status === 401) {
            renderUnauthorizedPanel(dashboardContent, "Your session has expired. Please sign in again.");
            return;
        }
        showAlert(dashboardAlert, "error", error.message);
    }
}

historyStatusFilter?.addEventListener("change", renderRunHistory);
document.getElementById("dashboardEmergencyBtn")?.addEventListener("click", () => openEmergencyModal());
document.getElementById("proofModalEmergencyBtn")?.addEventListener("click", () => {
    closeModal(proofModal);
    openEmergencyModal();
});
closeProofModalBtn?.addEventListener("click", () => closeModal(proofModal));
proofModal?.addEventListener("click", (e) => {
    if (e.target === proofModal) closeModal(proofModal);
});

[closeCertModalBtn, closeCertFooterBtn].forEach((btn) => {
    btn?.addEventListener("click", () => closeModal(certModal));
});
certModal?.addEventListener("click", (e) => {
    if (e.target === certModal) closeModal(certModal);
});
document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
        closeModal(proofModal);
        closeModal(certModal);
    }
});
printCertBtn?.addEventListener("click", () => window.print());
downloadCertPdfBtn?.addEventListener("click", async () => {
    if (!activeCertificateCode || isDemoDashboard) return;
    downloadCertPdfBtn.disabled = true;
    downloadCertPdfBtn.textContent = "Generating PDF...";
    try {
        await certificateService.downloadCertificatePdf(activeCertificateCode);
    } catch (error) {
        showAlert(dashboardAlert, "error", error.message);
    } finally {
        downloadCertPdfBtn.disabled = false;
        downloadCertPdfBtn.textContent = "Download PDF";
    }
});

initSharedLayout();
loadDashboard();
