import { adminService } from "../services/admin-service.js";
import { safetyService } from "../services/safety-service.js";
import { closeModal, escapeHtml, formatDate, formatDateTime, openModal, showAlert } from "../ui/layout.js";
import { drawRouteOnCanvas } from "../ui/route-map.js";

let cachedAdminGpsRuns = [];

export function bindRunSafeAdminEvents({ onReload }) {
    document.getElementById("closeAdminGpsModalBtn")?.addEventListener("click", () => closeModal("adminGpsRouteModal"));

    document.getElementById("adminSafetyConfigForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const alertBox = document.getElementById("adminSafetyConfigAlert");
        const payload = {
            regionLabel: document.getElementById("scRegionLabel").value.trim(),
            emergencyServiceNumber: document.getElementById("scEmergencyNum").value.trim(),
            ambulanceNumber: document.getElementById("scAmbulanceNum").value.trim(),
            availabilityNotice: document.getElementById("scAvailabilityNotice").value.trim(),
            firstAidGuidance: document.getElementById("scFirstAid").value.trim(),
            heatExhaustionSigns: document.getElementById("scHeatSigns").value.trim(),
            dehydrationSigns: document.getElementById("scDehydrationSigns").value.trim(),
            whenToStop: document.getElementById("scWhenToStop").value.trim(),
            seekHelpGuidance: document.getElementById("scSeekHelp").value.trim(),
            emergencyInstructions: document.getElementById("scInstructions").value.trim()
        };
        try {
            await adminService.updateSafetyConfig(payload);
            showAlert(alertBox, "success", "Emergency & medical guidance configuration saved.");
        } catch (err) {
            showAlert(alertBox, "error", err.message);
        }
    });

    window.__reloadRunSafeAdmin = onReload;
}

export async function loadAndRenderRunSafeAdmin(allParticipants = [], { onOpenSubmissionReview }) {
    const [gpsRuns, safetyCfg, incidents, reports, groups, buddyProfiles] = await Promise.all([
        adminService.listAdminGpsRuns().catch(() => []),
        safetyService.getConfig().catch(() => null),
        adminService.listSafetyIncidents().catch(() => []),
        adminService.listBuddyReports().catch(() => []),
        adminService.listAdminGroupRuns().catch(() => []),
        adminService.listAdminBuddyProfiles().catch(() => [])
    ]);

    cachedAdminGpsRuns = gpsRuns || [];

    const setTxt = (id, v) => {
        const el = document.getElementById(id);
        if (el) el.textContent = v;
    };
    setTxt("navCountGpsRuns", String(cachedAdminGpsRuns.length));
    setTxt("navCountIncidents", String((incidents || []).length));
    setTxt("navCountReports", String((reports || []).filter((r) => r.status === "OPEN").length));
    setTxt("navCountGroups", String((groups || []).length));

    setTxt("adminGpsRunsBadge", `${cachedAdminGpsRuns.length} GPS Runs`);
    setTxt("adminReportsBadge", `${(reports || []).length} Reports`);
    setTxt("adminBuddyGroupsBadge", `${(groups || []).length} Group Runs`);

    renderGpsRuns(cachedAdminGpsRuns, onOpenSubmissionReview);
    renderSafetyConfigForm(safetyCfg);
    renderIncidents(incidents || []);
    renderReports(reports || []);
    renderAccountRestrictions(allParticipants || []);
    renderGroups(groups || []);
    renderBuddyProfiles(buddyProfiles || []);
}

function renderGpsRuns(runs, onOpenSubmissionReview) {
    const tbody = document.getElementById("adminGpsRunsBody");
    if (!tbody) return;
    if (!runs.length) {
        tbody.innerHTML = `<tr><td colspan="8" style="text-align:center;">No GPS runs recorded yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = runs.map((r) => `
        <tr>
            <td><strong>${escapeHtml(r.participantName)}</strong><br><small class="text-muted">${escapeHtml(r.participantEmail)}</small></td>
            <td>${escapeHtml(r.eventTitle || "Free Run")} <small class="text-muted">${escapeHtml(r.category || "")}</small></td>
            <td><strong>${Number(r.distanceKm || 0).toFixed(2)} km</strong></td>
            <td><code>${escapeHtml(r.durationFormatted)}</code> · <code>${escapeHtml(r.averagePace || "--")}</code></td>
            <td>${r.estimatedSteps ?? 0}</td>
            <td><span class="badge ${r.emergencyStatus === "ASSISTANCE_REQUESTED" ? "badge-danger" : "badge-info"}">${escapeHtml(r.emergencyStatus || "NORMAL")}</span></td>
            <td>${r.submissionId ? `<span class="badge badge-info">#${r.submissionId} · ${escapeHtml(r.submissionStatus)}</span>` : `<span class="text-muted">Private (${escapeHtml(r.status)})</span>`}</td>
            <td>
                <div class="action-group">
                    ${r.submissionId
                        ? `<button type="button" class="btn btn-sm btn-outline" data-admin-gps-route="${r.id}">Route</button>
                           <button type="button" class="btn btn-sm btn-primary" data-admin-gps-verify="${r.submissionId}">Verify</button>`
                        : `<span class="text-muted" style="font-size:0.78rem;">Unsubmitted</span>`}
                </div>
            </td>
        </tr>
    `).join("");

    tbody.querySelectorAll("[data-admin-gps-route]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const run = cachedAdminGpsRuns.find((x) => String(x.id) === btn.dataset.adminGpsRoute);
            if (!run) return;
            let pts = [];
            try { pts = run.routePointsJson ? JSON.parse(run.routePointsJson) : []; } catch { pts = []; }
            document.getElementById("adminGpsModalHeading").textContent = `Submitted GPS Route — ${run.participantName} (#${run.id})`;
            document.getElementById("adminGpsModalMeta").textContent = `${run.distanceKm} km in ${run.durationFormatted} · Avg Pace ${run.averagePace} · Steps ${run.estimatedSteps}`;
            openModal("adminGpsRouteModal");
            setTimeout(() => drawRouteOnCanvas(document.getElementById("adminGpsRouteCanvas"), pts), 40);
        });
    });

    tbody.querySelectorAll("[data-admin-gps-verify]").forEach((btn) => {
        btn.addEventListener("click", () => {
            if (typeof onOpenSubmissionReview === "function") {
                onOpenSubmissionReview(Number(btn.dataset.adminGpsVerify));
            }
        });
    });
}

function renderSafetyConfigForm(cfg) {
    if (!cfg) return;
    document.getElementById("scRegionLabel").value = cfg.regionLabel || "";
    document.getElementById("scEmergencyNum").value = cfg.emergencyServiceNumber || "";
    document.getElementById("scAmbulanceNum").value = cfg.ambulanceNumber || "";
    document.getElementById("scAvailabilityNotice").value = cfg.availabilityNotice || "";
    document.getElementById("scFirstAid").value = cfg.firstAidGuidance || "";
    document.getElementById("scHeatSigns").value = cfg.heatExhaustionSigns || "";
    document.getElementById("scDehydrationSigns").value = cfg.dehydrationSigns || "";
    document.getElementById("scWhenToStop").value = cfg.whenToStop || "";
    document.getElementById("scSeekHelp").value = cfg.seekHelpGuidance || "";
    document.getElementById("scInstructions").value = cfg.emergencyInstructions || "";
}

function renderIncidents(incidents) {
    const tbody = document.getElementById("adminSafetyIncidentsBody");
    if (!tbody) return;
    if (!incidents.length) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;">No emergency assistance requests logged.</td></tr>`;
        return;
    }
    tbody.innerHTML = incidents.map((i) => `
        <tr>
            <td><strong>${escapeHtml(i.participantName)}</strong></td>
            <td><code>${escapeHtml(i.actionType)}</code></td>
            <td>${i.gpsRunId ? `#${i.gpsRunId}` : "—"}</td>
            <td>${i.locationSharingActive ? "Active consent share" : "Off / Revoked"}</td>
            <td><span class="badge ${i.status === "ASSISTANCE_REQUESTED" ? "badge-danger" : "badge-approved"}">${escapeHtml(i.status)}</span></td>
            <td>${escapeHtml(formatDateTime(i.requestedAt))}</td>
        </tr>
    `).join("");
}

function renderReports(reports) {
    const tbody = document.getElementById("adminSafetyReportsBody");
    if (!tbody) return;
    if (!reports.length) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;">No community safety reports filed.</td></tr>`;
        return;
    }
    tbody.innerHTML = reports.map((r) => `
        <tr>
            <td><strong>${escapeHtml(r.reportedUserName)}</strong><br><small class="text-muted">${escapeHtml(r.reportedUserEmail)}</small></td>
            <td>${escapeHtml(r.reporterName)}</td>
            <td><span class="badge badge-warning">${escapeHtml(r.reason)}</span><div class="text-muted" style="font-size:0.8rem;">${escapeHtml(r.details)}</div></td>
            <td><span class="badge ${r.status === "OPEN" ? "badge-danger" : "badge-approved"}">${escapeHtml(r.status)}</span></td>
            <td><span class="badge ${r.reportedUserRestricted ? "badge-danger" : "badge-info"}">${r.reportedUserRestricted ? "RESTRICTED" : "ACTIVE"}</span></td>
            <td>
                <div class="action-group">
                    <button type="button" class="btn btn-sm btn-outline" data-rev-rep="${r.id}" data-rep-status="REVIEWED" data-rep-restrict="false">Mark Reviewed</button>
                    <button type="button" class="btn btn-sm btn-danger" data-rev-rep="${r.id}" data-rep-status="ACTION_TAKEN" data-rep-restrict="true">Action &amp; Restrict</button>
                    <button type="button" class="btn btn-sm btn-ghost" data-rev-rep="${r.id}" data-rep-status="DISMISSED" data-rep-restrict="false">Dismiss</button>
                </div>
            </td>
        </tr>
    `).join("");

    tbody.querySelectorAll("[data-rev-rep]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await adminService.reviewBuddyReport(Number(btn.dataset.revRep), {
                status: btn.dataset.repStatus,
                adminNote: `Reviewed by admin (${btn.dataset.repStatus})`,
                restrictReportedUser: btn.dataset.repRestrict === "true"
            });
            if (typeof window.__reloadRunSafeAdmin === "function") await window.__reloadRunSafeAdmin();
        });
    });
}

function renderAccountRestrictions(participants) {
    const tbody = document.getElementById("adminAccountSafetyBody");
    if (!tbody) return;
    if (!participants.length) {
        tbody.innerHTML = `<tr><td colspan="4" style="text-align:center;">No participants loaded.</td></tr>`;
        return;
    }
    tbody.innerHTML = participants.map((p) => `
        <tr>
            <td><strong>${escapeHtml(p.fullName)}</strong><br><small class="text-muted">${escapeHtml(p.email)}</small></td>
            <td>${escapeHtml(p.city || "—")}</td>
            <td><span class="badge ${p.restricted ? "badge-danger" : "badge-approved"}">${p.restricted ? "RESTRICTED" : "ACTIVE"}</span></td>
            <td>
                <button type="button" class="btn btn-sm ${p.restricted ? "btn-success" : "btn-danger"}" data-toggle-restrict="${p.id}" data-next-restrict="${!p.restricted}">
                    ${p.restricted ? "Unrestrict Account" : "Restrict Account"}
                </button>
            </td>
        </tr>
    `).join("");

    tbody.querySelectorAll("[data-toggle-restrict]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await adminService.setUserRestricted(Number(btn.dataset.toggleRestrict), btn.dataset.nextRestrict === "true");
            if (typeof window.__reloadRunSafeAdmin === "function") await window.__reloadRunSafeAdmin();
        });
    });
}

function renderGroups(groups) {
    const tbody = document.getElementById("adminBuddyGroupsBody");
    if (!tbody) return;
    if (!groups.length) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;">No group runs scheduled yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = groups.map((g) => `
        <tr>
            <td><strong>${escapeHtml(g.title)}</strong> <small class="badge badge-info">${escapeHtml(g.visibility)}</small></td>
            <td>${escapeHtml(g.creatorName)}</td>
            <td>${escapeHtml(formatDate(g.runDate))} ${escapeHtml(g.startTime)} · ${escapeHtml(g.meetingPoint)} (${escapeHtml(g.cityArea)})</td>
            <td>${g.memberCount}/${g.maxMembers}</td>
            <td><span class="badge ${g.status === "CANCELLED" ? "badge-rejected" : "badge-info"}">${escapeHtml(g.status)}</span></td>
            <td>
                ${g.status !== "CANCELLED" && g.status !== "COMPLETED"
                    ? `<button type="button" class="btn btn-sm btn-danger" data-admin-cancel-grp="${g.id}">Cancel Group</button>`
                    : `<span class="text-muted">—</span>`}
            </td>
        </tr>
    `).join("");

    tbody.querySelectorAll("[data-admin-cancel-grp]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await adminService.cancelAdminGroupRun(Number(btn.dataset.adminCancelGrp));
            if (typeof window.__reloadRunSafeAdmin === "function") await window.__reloadRunSafeAdmin();
        });
    });
}

function renderBuddyProfiles(profiles) {
    const tbody = document.getElementById("adminBuddyProfilesBody");
    if (!tbody) return;
    if (!profiles.length) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align:center;">No Run With Me buddy profiles created yet.</td></tr>`;
        return;
    }
    tbody.innerHTML = profiles.map((p) => `
        <tr>
            <td><strong>${escapeHtml(p.displayName)}</strong><br><small class="text-muted">${escapeHtml(p.email)}</small></td>
            <td>${escapeHtml(p.cityArea)}</td>
            <td>${escapeHtml(p.paceRangeLabel)} · ${escapeHtml(p.preferredDistance)} (${escapeHtml(p.experienceLevel)})</td>
            <td>${p.visible ? "Public" : "Hidden"}</td>
            <td>${p.reportCount ?? 0}</td>
            <td><span class="badge ${p.restricted ? "badge-danger" : "badge-approved"}">${p.restricted ? "RESTRICTED" : "ACTIVE"}</span></td>
        </tr>
    `).join("");
}
