import { getAuthToken, resolveBackendAssetUrl } from "../config.js";
import { adminService } from "../services/admin-service.js";
import { authService } from "../services/auth-service.js";
import { certificateService } from "../services/certificate-service.js";
import { communityService } from "../services/community-service.js";
import { eventService } from "../services/event-service.js";
import { leaderboardService } from "../services/leaderboard-service.js";
import { bindRunSafeAdminEvents, loadAndRenderRunSafeAdmin } from "./admin-runsafe.js";
import {
    applyBackendValidationErrors,
    clearAlert,
    closeModal,
    escapeHtml,
    initSharedLayout,
    openModal,
    renderForbiddenPanel,
    renderUnauthorizedPanel,
    setButtonLoading,
    setFieldError,
    showAlert,
    statusBadgeClass,
    syncAuthNavigation
} from "../ui/layout.js";

const adminGateContainer = document.getElementById("adminGateContainer");
const adminContent = document.getElementById("adminContent");
const adminAlert = document.getElementById("adminAlert");
const refreshAdminBtn = document.getElementById("refreshAdminBtn");

const sidebarAdminName = document.getElementById("sidebarAdminName");
const sidebarAdminEmail = document.getElementById("sidebarAdminEmail");
const sidebarLogoutBtn = document.getElementById("sidebarLogoutBtn");
const profileLogoutBtn = document.getElementById("profileLogoutBtn");
const profileAdminName = document.getElementById("profileAdminName");
const profileAdminEmail = document.getElementById("profileAdminEmail");
const profileAdminRole = document.getElementById("profileAdminRole");
const profileAdminJoined = document.getElementById("profileAdminJoined");

const navCountParticipants = document.getElementById("navCountParticipants");
const navCountEvents = document.getElementById("navCountEvents");
const navCountRegistrations = document.getElementById("navCountRegistrations");
const navCountPending = document.getElementById("navCountPending");
const navCountLeaderboard = document.getElementById("navCountLeaderboard");
const navCountCertificates = document.getElementById("navCountCertificates");
const navCountCommunity = document.getElementById("navCountCommunity");

const statParticipants = document.getElementById("adminStatParticipants");
const statActiveEvents = document.getElementById("adminStatActiveEvents");
const statTotalSubmissions = document.getElementById("adminStatTotalSubmissions");
const statPending = document.getElementById("adminStatPending");
const statCompletedEvents = document.getElementById("adminStatCompletedEvents");
const statCertificates = document.getElementById("adminStatCertificates");

const overviewPendingBody = document.getElementById("overviewPendingBody");
const adminLeaderboardSnapshotBody = document.getElementById("adminLeaderboardSnapshotBody");
const adminParticipantsBody = document.getElementById("adminParticipantsBody");
const adminParticipantsCountBadge = document.getElementById("adminParticipantsCountBadge");
const participantSearchInput = document.getElementById("participantSearchInput");

const adminEventsBody = document.getElementById("adminEventsBody");
const adminManagedEventsBadge = document.getElementById("adminManagedEventsBadge");
const adminRegistrationsBody = document.getElementById("adminRegistrationsBody");
const adminRegistrationsBadge = document.getElementById("adminRegistrationsBadge");
const regEventFilterSelect = document.getElementById("regEventFilterSelect");

const submissionsBody = document.getElementById("adminSubmissionsBody");
const adminLeaderboardFullBody = document.getElementById("adminLeaderboardFullBody");
const adminBoardEventFilter = document.getElementById("adminBoardEventFilter");
const adminBoardCategoryFilter = document.getElementById("adminBoardCategoryFilter");

const adminCertificatesBody = document.getElementById("adminCertificatesBody");
const adminCertificatesCountBadge = document.getElementById("adminCertificatesCountBadge");

// Community Management Elements
const adminCommunityBadge = document.getElementById("adminCommunityBadge");
const adminCommunityBody = document.getElementById("adminCommunityBody");
const commFormTitle = document.getElementById("commFormTitle");
const resetCommFormBtn = document.getElementById("resetCommFormBtn");
const commAdminFormAlert = document.getElementById("commAdminFormAlert");
const adminCommunityForm = document.getElementById("adminCommunityForm");
const commEditId = document.getElementById("commEditId");
const commCatSelect = document.getElementById("commCatSelect");
const commActTitle = document.getElementById("commActTitle");
const commActDate = document.getElementById("commActDate");
const commActTime = document.getElementById("commActTime");
const commActLocation = document.getElementById("commActLocation");
const commWaterBody = document.getElementById("commWaterBody");
const commMeetingPoint = document.getElementById("commMeetingPoint");
const commOrganizer = document.getElementById("commOrganizer");
const commContact = document.getElementById("commContact");
const commCapacity = document.getElementById("commCapacity");
const commFeaturedCheck = document.getElementById("commFeaturedCheck");
const commSafety = document.getElementById("commSafety");
const commDesc = document.getElementById("commDesc");
const commImageInput = document.getElementById("commImageInput");
const saveCommActivityBtn = document.getElementById("saveCommActivityBtn");

const communityVolunteersModal = document.getElementById("communityVolunteersModal");
const closeVolModalBtn = document.getElementById("closeVolModalBtn");
const volModalAlert = document.getElementById("volModalAlert");
const volModalTitle = document.getElementById("volModalTitle");
const volModalSubtitle = document.getElementById("volModalSubtitle");
const exportVolunteersCsvBtn = document.getElementById("exportVolunteersCsvBtn");
const volModalTableBody = document.getElementById("volModalTableBody");

const communityImpactModal = document.getElementById("communityImpactModal");
const closeImpactModalBtn = document.getElementById("closeImpactModalBtn");
const cancelImpactModalBtn = document.getElementById("cancelImpactModalBtn");
const impactModalAlert = document.getElementById("impactModalAlert");
const recordImpactForm = document.getElementById("recordImpactForm");
const impactActivityId = document.getElementById("impactActivityId");
const impactTreesInput = document.getElementById("impactTreesInput");
const impactWasteInput = document.getElementById("impactWasteInput");
const impactHoursInput = document.getElementById("impactHoursInput");
const impactCompleteCheck = document.getElementById("impactCompleteCheck");
const impactNotesInput = document.getElementById("impactNotesInput");
const saveImpactBtn = document.getElementById("saveImpactBtn");

const tabButtons = document.querySelectorAll("[data-status-tab]");
const sidebarNavButtons = document.querySelectorAll("[data-admin-section]");
const viewPanels = document.querySelectorAll("[data-view-panel]");

const reviewModal = document.getElementById("adminReviewModal");
const closeReviewModalBtn = document.getElementById("closeReviewModalBtn");
const reviewModalAlert = document.getElementById("reviewModalAlert");
const reviewSummary = document.getElementById("reviewSummary");
const reviewProofImg = document.getElementById("reviewProofImg");
const reviewSubmissionId = document.getElementById("reviewSubmissionId");
const reviewNoteInput = document.getElementById("reviewNoteInput");
const approveRunBtn = document.getElementById("approveRunBtn");
const rejectRunBtn = document.getElementById("rejectRunBtn");

const createEventForm = document.getElementById("createEventForm");
const createEventAlert = document.getElementById("createEventAlert");
const createEventBtn = document.getElementById("createEventBtn");

const editEventModal = document.getElementById("editEventModal");
const closeEditEventModalBtn = document.getElementById("closeEditEventModalBtn");
const cancelEditEventBtn = document.getElementById("cancelEditEventBtn");
const editEventForm = document.getElementById("editEventForm");
const editEventAlert = document.getElementById("editEventAlert");
const editEventId = document.getElementById("editEventId");
const editEvTitle = document.getElementById("editEvTitle");
const editEvSubtitle = document.getElementById("editEvSubtitle");
const editEvStartDate = document.getElementById("editEvStartDate");
const editEvEndDate = document.getElementById("editEvEndDate");
const editEvStatus = document.getElementById("editEvStatus");
const editEvDescription = document.getElementById("editEvDescription");
const saveEditEventBtn = document.getElementById("saveEditEventBtn");

const deleteEventModal = document.getElementById("deleteEventModal");
const closeDeleteEventModalBtn = document.getElementById("closeDeleteEventModalBtn");
const cancelDeleteEventBtn = document.getElementById("cancelDeleteEventBtn");
const deleteEventAlert = document.getElementById("deleteEventAlert");
const deleteEventConfirmText = document.getElementById("deleteEventConfirmText");
const deleteEventId = document.getElementById("deleteEventId");
const confirmDeleteEventBtn = document.getElementById("confirmDeleteEventBtn");

let activeSection = "overview";
let activeStatusFilter = "";
let allSubmissions = [];
let allEvents = [];
let allParticipants = [];
let allRegistrations = [];
let allCertificates = [];
let allLeaderboardEntries = [];
let allCommunityCategories = [];
let allCommunityActivities = [];
let currentVolunteersList = [];
let currentVolunteersActivity = null;
let overviewStats = null;

function switchAdminSection(sectionName) {
    activeSection = sectionName;
    sidebarNavButtons.forEach((btn) => {
        btn.classList.toggle("is-active", btn.dataset.adminSection === sectionName);
    });
    viewPanels.forEach((panel) => {
        panel.classList.toggle("hidden", panel.dataset.viewPanel !== sectionName);
    });
}

function performLogout() {
    authService.logout();
    window.location.href = "login.html";
}

function validateEventFields(fields) {
    let valid = true;
    if (fields.title.length < 3) {
        setFieldError(fields.ids.title, "Enter an event title (at least 3 characters).");
        valid = false;
    } else {
        setFieldError(fields.ids.title, "");
    }

    if (!fields.startDate) {
        setFieldError(fields.ids.startDate, "Select a start date.");
        valid = false;
    } else {
        setFieldError(fields.ids.startDate, "");
    }

    if (!fields.endDate || (fields.startDate && fields.endDate < fields.startDate)) {
        setFieldError(fields.ids.endDate, "End date must be on or after start date.");
        valid = false;
    } else {
        setFieldError(fields.ids.endDate, "");
    }

    if (!fields.distances.length) {
        setFieldError(fields.ids.distances, "Select at least one distance category.");
        valid = false;
    } else {
        setFieldError(fields.ids.distances, "");
    }

    if (fields.description.length < 10) {
        setFieldError(fields.ids.description, "Provide at least 10 characters describing the event.");
        valid = false;
    } else {
        setFieldError(fields.ids.description, "");
    }

    return valid;
}

function renderOverviewAndStats() {
    const s = overviewStats || {};
    const pendingCount = s.pendingVerifications ?? allSubmissions.filter((item) => item.status === "PENDING").length;

    statParticipants.textContent = String(s.totalParticipants ?? allParticipants.filter((p) => p.role === "PARTICIPANT").length);
    statActiveEvents.textContent = String(s.activeEvents ?? allEvents.filter((e) => e.status === "OPEN").length);
    statTotalSubmissions.textContent = String(s.totalSubmissions ?? allSubmissions.length);
    statPending.textContent = String(pendingCount);
    statCompletedEvents.textContent = String(s.completedEvents ?? allEvents.filter((e) => e.status === "CLOSED").length);
    statCertificates.textContent = String(s.certificatesGenerated ?? allCertificates.length);

    if (navCountParticipants) navCountParticipants.textContent = String(allParticipants.length);
    if (navCountEvents) navCountEvents.textContent = String(allEvents.length);
    if (navCountRegistrations) navCountRegistrations.textContent = String(allRegistrations.length);
    if (navCountPending) navCountPending.textContent = String(pendingCount);
    if (navCountLeaderboard) navCountLeaderboard.textContent = String(allLeaderboardEntries.length);
    if (navCountCertificates) navCountCertificates.textContent = String(allCertificates.length);
    if (navCountCommunity) navCountCommunity.textContent = String(allCommunityActivities.length);

    if (overviewPendingBody) {
        const pendingItems = allSubmissions.filter((item) => item.status === "PENDING").slice(0, 5);
        if (!pendingItems.length) {
            overviewPendingBody.innerHTML = `
                <tr>
                    <td colspan="4" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                        All submitted runs have been reviewed.
                    </td>
                </tr>
            `;
        } else {
            overviewPendingBody.innerHTML = pendingItems.map((item) => `
                <tr>
                    <td><strong>${escapeHtml(item.participantName)}</strong></td>
                    <td>${escapeHtml(item.eventTitle)} <span class="distance-chip">${escapeHtml(item.category)}</span></td>
                    <td class="mono">${Number(item.distanceKm).toFixed(2)} km · ${escapeHtml(item.duration)}</td>
                    <td>
                        <button type="button" class="btn btn-sm btn-primary" data-inspect-submission="${escapeHtml(item.id)}">Review</button>
                    </td>
                </tr>
            `).join("");
            bindInspectSubmissionButtons(overviewPendingBody);
        }
    }

    if (adminLeaderboardSnapshotBody) {
        const top5 = allLeaderboardEntries.slice(0, 5);
        if (!top5.length) {
            adminLeaderboardSnapshotBody.innerHTML = `
                <tr>
                    <td colspan="3" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                        No verified runs ranked yet.
                    </td>
                </tr>
            `;
        } else {
            adminLeaderboardSnapshotBody.innerHTML = top5.map((entry) => `
                <tr>
                    <td><strong>#${entry.rank}</strong></td>
                    <td>${escapeHtml(entry.runnerName)} <span class="distance-chip">${escapeHtml(entry.category)}</span></td>
                    <td class="mono">${escapeHtml(entry.duration)}</td>
                </tr>
            `).join("");
        }
    }
}

function bindInspectSubmissionButtons(container) {
    container.querySelectorAll("[data-inspect-submission]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const sub = allSubmissions.find((s) => String(s.id) === btn.dataset.inspectSubmission);
            if (sub) openReviewModal(sub);
        });
    });
}

function renderSubmissions() {
    const filtered = allSubmissions.filter(
        (item) => !activeStatusFilter || item.status === activeStatusFilter
    );

    if (!filtered.length) {
        submissionsBody.innerHTML = `
            <tr>
                <td colspan="6" style="text-align: center; padding: 1.5rem; color: var(--text-secondary);">
                    No submissions in this queue.
                </td>
            </tr>
        `;
        return;
    }

    submissionsBody.innerHTML = filtered.map((item) => `
        <tr>
            <td>
                <strong>${escapeHtml(item.participantName)}</strong><br>
                <span class="section-sub" style="font-size:0.78rem;">${escapeHtml(item.participantEmail)}</span>
            </td>
            <td>
                <strong>${escapeHtml(item.eventTitle)}</strong><br>
                <span class="distance-chip">${escapeHtml(item.category)}</span>
            </td>
            <td class="mono">
                ${Number(item.distanceKm).toFixed(2)} km<br>
                ${escapeHtml(item.duration)} (${escapeHtml(item.pace || "—")})
            </td>
            <td class="mono">${escapeHtml(item.runDate)}</td>
            <td><span class="badge ${statusBadgeClass(item.status)}">${escapeHtml(item.status)}</span></td>
            <td>
                <button type="button" class="btn btn-sm btn-primary" data-inspect-submission="${escapeHtml(item.id)}">
                    Inspect &amp; Review
                </button>
            </td>
        </tr>
    `).join("");

    bindInspectSubmissionButtons(submissionsBody);
}

function populateEventFilterDropdowns() {
    const optionsHtml = `<option value="">All Events</option>` + allEvents
        .map((ev) => `<option value="${escapeHtml(ev.id)}">${escapeHtml(ev.title)}</option>`)
        .join("");

    if (regEventFilterSelect) {
        const current = regEventFilterSelect.value;
        regEventFilterSelect.innerHTML = optionsHtml;
        regEventFilterSelect.value = current;
    }
    if (adminBoardEventFilter) {
        const current = adminBoardEventFilter.value;
        adminBoardEventFilter.innerHTML = optionsHtml;
        adminBoardEventFilter.value = current;
    }
}

function renderManagedEvents() {
    if (!adminEventsBody) return;
    if (adminManagedEventsBadge) {
        adminManagedEventsBadge.textContent = `${allEvents.length} event${allEvents.length === 1 ? "" : "s"}`;
    }

    if (!allEvents.length) {
        adminEventsBody.innerHTML = `
            <tr>
                <td colspan="6" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                    No events published yet.
                </td>
            </tr>
        `;
        return;
    }

    adminEventsBody.innerHTML = allEvents.map((ev) => `
        <tr>
            <td>
                <strong>${escapeHtml(ev.title)}</strong>
                ${ev.subtitle ? `<br><span class="section-sub" style="font-size:0.78rem;">${escapeHtml(ev.subtitle)}</span>` : ""}
            </td>
            <td>${(ev.distances || []).map((d) => `<span class="distance-chip">${escapeHtml(d)}</span>`).join(" ")}</td>
            <td class="mono">${escapeHtml(ev.startDate)} → ${escapeHtml(ev.endDate)}</td>
            <td class="mono">${ev.participantsCount ?? 0}</td>
            <td>
                <select class="form-control" style="min-width: 118px; padding: 0.35rem 0.5rem;" data-event-status="${escapeHtml(ev.id)}" aria-label="Status for ${escapeHtml(ev.title)}">
                    <option value="OPEN" ${ev.status === "OPEN" ? "selected" : ""}>OPEN</option>
                    <option value="UPCOMING" ${ev.status === "UPCOMING" ? "selected" : ""}>UPCOMING</option>
                    <option value="CLOSED" ${ev.status === "CLOSED" ? "selected" : ""}>CLOSED</option>
                </select>
            </td>
            <td>
                <div style="display:flex; gap:0.4rem; flex-wrap:wrap;">
                    <button type="button" class="btn btn-sm btn-outline" data-edit-event="${escapeHtml(ev.id)}">Edit</button>
                    <button type="button" class="btn btn-sm btn-danger" data-delete-event="${escapeHtml(ev.id)}">Delete</button>
                </div>
            </td>
        </tr>
    `).join("");

    adminEventsBody.querySelectorAll("[data-event-status]").forEach((select) => {
        select.addEventListener("change", async () => {
            const eventId = Number(select.dataset.eventStatus);
            const nextStatus = select.value;
            select.disabled = true;
            try {
                await adminService.updateEventStatus(eventId, nextStatus);
                showAlert(adminAlert, "success", `Updated event #${eventId} status to ${nextStatus}.`);
                await loadAdminData();
            } catch (error) {
                showAlert(adminAlert, "error", error.message);
                await loadAdminData();
            }
        });
    });

    adminEventsBody.querySelectorAll("[data-edit-event]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const ev = allEvents.find((item) => String(item.id) === btn.dataset.editEvent);
            if (ev) openEditEventModal(ev);
        });
    });

    adminEventsBody.querySelectorAll("[data-delete-event]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const ev = allEvents.find((item) => String(item.id) === btn.dataset.deleteEvent);
            if (ev) openDeleteEventModal(ev);
        });
    });
}

function renderParticipants() {
    if (!adminParticipantsBody) return;
    const q = (participantSearchInput?.value || "").trim().toLowerCase();
    const filtered = allParticipants.filter((p) => {
        if (!q) return true;
        return (p.fullName || "").toLowerCase().includes(q)
            || (p.email || "").toLowerCase().includes(q)
            || (p.city || "").toLowerCase().includes(q);
    });

    if (adminParticipantsCountBadge) {
        adminParticipantsCountBadge.textContent = `${allParticipants.length} account${allParticipants.length === 1 ? "" : "s"}`;
    }

    if (!filtered.length) {
        adminParticipantsBody.innerHTML = `
            <tr>
                <td colspan="7" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                    No registered users match the filter.
                </td>
            </tr>
        `;
        return;
    }

    adminParticipantsBody.innerHTML = filtered.map((p) => `
        <tr>
            <td>
                <strong>${escapeHtml(p.fullName)}</strong><br>
                <span class="section-sub" style="font-size:0.78rem;">${escapeHtml(p.email)}</span>
            </td>
            <td>
                <span class="badge ${p.role === "ADMIN" ? "badge-demo" : "badge-info"}">${escapeHtml(p.role)}</span>
            </td>
            <td>${escapeHtml(p.city || "—")}</td>
            <td class="mono">${escapeHtml(p.joinedDate || "—")}</td>
            <td class="mono">${p.registrationsCount ?? 0}</td>
            <td class="mono">${p.approvedRunsCount ?? 0} (${Number(p.verifiedDistanceKm || 0).toFixed(2)} km)</td>
            <td class="mono">${p.certificatesCount ?? 0}</td>
        </tr>
    `).join("");
}

function renderRegistrations() {
    if (!adminRegistrationsBody) return;
    const selectedEventId = regEventFilterSelect?.value || "";
    const filtered = allRegistrations.filter(
        (reg) => !selectedEventId || String(reg.eventId) === selectedEventId
    );

    if (adminRegistrationsBadge) {
        adminRegistrationsBadge.textContent = `${filtered.length} enrollment${filtered.length === 1 ? "" : "s"}`;
    }

    if (!filtered.length) {
        adminRegistrationsBody.innerHTML = `
            <tr>
                <td colspan="6" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                    No event registrations found for the current filter.
                </td>
            </tr>
        `;
        return;
    }

    adminRegistrationsBody.innerHTML = filtered.map((reg) => `
        <tr>
            <td>
                <strong>${escapeHtml(reg.participantName)}</strong><br>
                <span class="section-sub" style="font-size:0.78rem;">${escapeHtml(reg.participantEmail)}</span>
            </td>
            <td>${escapeHtml(reg.city || "—")}</td>
            <td>
                <strong>${escapeHtml(reg.eventTitle)}</strong><br>
                <span class="section-sub" style="font-size:0.75rem;">${escapeHtml(reg.eventWindow)}</span>
            </td>
            <td><span class="distance-chip">${escapeHtml(reg.selectedDistance)}</span></td>
            <td><span class="badge ${statusBadgeClass(reg.eventStatus)}">${escapeHtml(reg.eventStatus)}</span></td>
            <td class="mono">${escapeHtml(reg.registeredAt)}</td>
        </tr>
    `).join("");
}

function renderFullLeaderboard() {
    if (!adminLeaderboardFullBody) return;
    const evId = adminBoardEventFilter?.value || "";
    const cat = adminBoardCategoryFilter?.value || "";
    const filtered = allLeaderboardEntries.filter((entry) => {
        return (!evId || String(entry.eventId) === evId) && (!cat || entry.category === cat);
    });

    if (!filtered.length) {
        adminLeaderboardFullBody.innerHTML = `
            <tr>
                <td colspan="8" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                    No verified leaderboard entries match the selected filters.
                </td>
            </tr>
        `;
        return;
    }

    adminLeaderboardFullBody.innerHTML = filtered.map((entry, idx) => `
        <tr>
            <td><strong>#${idx + 1}</strong></td>
            <td><strong>${escapeHtml(entry.runnerName)}</strong></td>
            <td>${escapeHtml(entry.city || "—")}</td>
            <td>${escapeHtml(entry.eventTitle)}</td>
            <td><span class="distance-chip">${escapeHtml(entry.category)}</span></td>
            <td class="mono">${Number(entry.distanceKm).toFixed(2)} km</td>
            <td class="mono"><strong>${escapeHtml(entry.duration)}</strong></td>
            <td class="mono">${escapeHtml(entry.pace || "—")}</td>
        </tr>
    `).join("");
}

function renderCertificates() {
    if (!adminCertificatesBody) return;
    if (adminCertificatesCountBadge) {
        adminCertificatesCountBadge.textContent = `${allCertificates.length} issued`;
    }

    if (!allCertificates.length) {
        adminCertificatesBody.innerHTML = `
            <tr>
                <td colspan="6" style="text-align:center; padding: 1.25rem; color: var(--text-secondary);">
                    No completion certificates issued yet. Approve a run to generate one automatically.
                </td>
            </tr>
        `;
        return;
    }

    adminCertificatesBody.innerHTML = allCertificates.map((c) => `
        <tr>
            <td>
                <code class="mono">${escapeHtml(c.certificateNumber)}</code><br>
                <span class="section-sub" style="font-size:0.75rem;">Issued ${escapeHtml(c.issueDate)}</span>
            </td>
            <td><strong>${escapeHtml(c.participantName)}</strong></td>
            <td>
                <strong>${escapeHtml(c.eventTitle)}</strong><br>
                <span class="distance-chip">${escapeHtml(c.category)}</span>
            </td>
            <td class="mono">
                ${Number(c.distanceKm).toFixed(2)} km<br>
                ${escapeHtml(c.officialDuration)}
            </td>
            <td class="mono">${escapeHtml(c.runDate || "—")}</td>
            <td>
                <div style="display:flex; gap:0.45rem; flex-wrap:wrap;">
                    <a href="certificate.html?code=${encodeURIComponent(c.certificateNumber)}" class="btn btn-sm btn-outline">Verify</a>
                    <button type="button" class="btn btn-sm btn-primary" data-admin-download-pdf="${escapeHtml(c.certificateNumber)}">Download PDF</button>
                </div>
            </td>
        </tr>
    `).join("");

    adminCertificatesBody.querySelectorAll("[data-admin-download-pdf]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const code = btn.dataset.adminDownloadPdf;
            setButtonLoading(btn, true, "...", "Download PDF");
            try {
                await certificateService.downloadCertificatePdf(code);
            } catch (error) {
                showAlert(adminAlert, "error", error.message);
            } finally {
                setButtonLoading(btn, false, "...", "Download PDF");
            }
        });
    });
}

function openReviewModal(sub) {
    clearAlert(reviewModalAlert);
    setFieldError("reviewNoteInput", "");
    reviewSubmissionId.value = sub.id;
    reviewNoteInput.value = sub.reviewNote || "";
    if (sub.proofUrl) {
        reviewProofImg.src = resolveBackendAssetUrl(sub.proofUrl);
        reviewProofImg.classList.remove("hidden");
    } else {
        reviewProofImg.classList.add("hidden");
    }
    const extra = [
        sub.trackingSource ? `Source: ${sub.trackingSource}` : "",
        sub.estimatedSteps ? `Steps: ${sub.estimatedSteps}` : "",
        sub.estimatedCalories ? `Calories: ${sub.estimatedCalories} kcal` : ""
    ].filter(Boolean).join(" · ");
    reviewSummary.textContent = `${sub.participantName} · ${sub.eventTitle} (${sub.category}) — ${Number(sub.distanceKm).toFixed(2)} km in ${sub.duration} on ${sub.runDate}${extra ? ` | ${extra}` : ""}`;
    openModal(reviewModal);
}

function renderCommunityManagement() {
    if (commCatSelect && allCommunityCategories.length) {
        const prevVal = commCatSelect.value;
        commCatSelect.innerHTML = allCommunityCategories
            .map((c) => `<option value="${escapeHtml(c.id)}">${escapeHtml(c.name)}</option>`)
            .join("");
        if (prevVal) commCatSelect.value = prevVal;
    }

    if (adminCommunityBadge) {
        adminCommunityBadge.textContent = `${allCommunityActivities.length} activit${allCommunityActivities.length === 1 ? "y" : "ies"}`;
    }
    if (!adminCommunityBody) return;

    if (!allCommunityActivities.length) {
        adminCommunityBody.innerHTML = `
            <tr><td colspan="7" style="text-align:center; padding:1.25rem; color:var(--text-secondary);">
                No community activities created yet.
            </td></tr>
        `;
        return;
    }

    adminCommunityBody.innerHTML = allCommunityActivities.map((act) => `
        <tr>
            <td><strong>${escapeHtml(act.title)}</strong>${act.featured ? ` <span class="badge badge-demo">Featured</span>` : ""}</td>
            <td><span class="badge badge-eco">${escapeHtml(act.categoryName)}</span></td>
            <td class="mono">${escapeHtml(act.activityDate)} ${escapeHtml(act.startTime)}<br><span class="section-sub" style="font-size:0.75rem;">${escapeHtml(act.location)}</span></td>
            <td class="mono">${act.registeredCount} / ${act.maxCapacity}</td>
            <td class="mono">${act.totalTreesPlanted || 0} trees<br>${Number(act.totalWasteCollectedKg || 0).toFixed(1)} kg</td>
            <td>
                <select class="form-control" style="min-width:118px; padding:0.3rem 0.45rem;" data-comm-status="${escapeHtml(act.id)}">
                    <option value="UPCOMING" ${act.status === "UPCOMING" ? "selected" : ""}>UPCOMING</option>
                    <option value="OPEN" ${act.status === "OPEN" ? "selected" : ""}>OPEN</option>
                    <option value="COMPLETED" ${act.status === "COMPLETED" ? "selected" : ""}>COMPLETED</option>
                    <option value="CANCELLED" ${act.status === "CANCELLED" ? "selected" : ""}>CANCELLED</option>
                </select>
            </td>
            <td>
                <div style="display:flex; gap:0.35rem; flex-wrap:wrap;">
                    <button type="button" class="btn btn-sm btn-outline" data-edit-comm="${escapeHtml(act.id)}">Edit</button>
                    <button type="button" class="btn btn-sm btn-outline" data-vol-comm="${escapeHtml(act.id)}">Volunteers</button>
                    <button type="button" class="btn btn-sm btn-primary" data-impact-comm="${escapeHtml(act.id)}">Impact</button>
                    <button type="button" class="btn btn-sm btn-danger" data-del-comm="${escapeHtml(act.id)}">Delete</button>
                </div>
            </td>
        </tr>
    `).join("");

    adminCommunityBody.querySelectorAll("[data-comm-status]").forEach((sel) => {
        sel.addEventListener("change", async () => {
            const id = Number(sel.dataset.commStatus);
            sel.disabled = true;
            try {
                await adminService.updateCommunityStatus(id, sel.value);
                showAlert(adminAlert, "success", `Updated community activity #${id} status to ${sel.value}.`);
                await loadAdminData();
            } catch (error) {
                showAlert(adminAlert, "error", error.message);
                await loadAdminData();
            }
        });
    });

    adminCommunityBody.querySelectorAll("[data-edit-comm]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const act = allCommunityActivities.find((a) => String(a.id) === btn.dataset.editComm);
            if (!act) return;
            commEditId.value = act.id;
            commCatSelect.value = String(act.categoryId);
            commActTitle.value = act.title;
            commActDate.value = act.activityDate;
            commActTime.value = act.startTime;
            commActLocation.value = act.location;
            commWaterBody.value = act.waterBodyName || "";
            commMeetingPoint.value = act.meetingPoint || "";
            commOrganizer.value = act.organizerName;
            commContact.value = act.organizerContact;
            commCapacity.value = act.maxCapacity;
            commFeaturedCheck.checked = Boolean(act.featured);
            commSafety.value = act.safetyInstructions || "";
            commDesc.value = act.description;
            commFormTitle.textContent = `Edit Activity #${act.id}`;
            saveCommActivityBtn.textContent = "Save Activity Changes";
            resetCommFormBtn.classList.remove("hidden");
        });
    });

    adminCommunityBody.querySelectorAll("[data-vol-comm]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const act = allCommunityActivities.find((a) => String(a.id) === btn.dataset.volComm);
            if (act) await openVolunteersModal(act);
        });
    });

    adminCommunityBody.querySelectorAll("[data-impact-comm]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const act = allCommunityActivities.find((a) => String(a.id) === btn.dataset.impactComm);
            if (!act) return;
            clearAlert(impactModalAlert);
            impactActivityId.value = act.id;
            impactTreesInput.value = "0";
            impactWasteInput.value = "0";
            impactHoursInput.value = "2";
            impactNotesInput.value = act.cleanupSummary || "";
            openModal(communityImpactModal);
        });
    });

    adminCommunityBody.querySelectorAll("[data-del-comm]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const id = Number(btn.dataset.delComm);
            if (!window.confirm(`Delete community activity #${id} and its volunteer records?`)) return;
            try {
                await adminService.deleteCommunityActivity(id);
                showAlert(adminAlert, "success", `Deleted community activity #${id}.`);
                await loadAdminData();
            } catch (error) {
                showAlert(adminAlert, "error", error.message);
            }
        });
    });
}

async function openVolunteersModal(act) {
    currentVolunteersActivity = act;
    clearAlert(volModalAlert);
    volModalTitle.textContent = `Volunteers — ${act.title}`;
    volModalSubtitle.textContent = `${act.activityDate} · ${act.location}`;
    volModalTableBody.innerHTML = `<tr><td colspan="5" style="text-align:center; padding:1rem;">Loading volunteers...</td></tr>`;
    openModal(communityVolunteersModal);

    try {
        currentVolunteersList = (await adminService.listCommunityVolunteers(act.id)) || [];
        if (!currentVolunteersList.length) {
            volModalTableBody.innerHTML = `<tr><td colspan="5" style="text-align:center; padding:1rem; color:var(--text-secondary);">No registered volunteers yet.</td></tr>`;
            return;
        }
        volModalTableBody.innerHTML = currentVolunteersList.map((v) => `
            <tr>
                <td><strong>${escapeHtml(v.participantName)}</strong><br><span class="section-sub" style="font-size:0.75rem;">${escapeHtml(v.participantEmail)}</span></td>
                <td><span class="badge ${v.status === "ATTENDED" ? "badge-approved" : v.status === "CANCELLED" ? "badge-rejected" : "badge-info"}">${escapeHtml(v.status)}</span></td>
                <td><input type="number" min="0" class="form-control" style="width:74px; padding:0.3rem;" data-vol-trees="${escapeHtml(v.registrationId)}" value="${v.verifiedTreesPlanted || 0}" ${v.status === "CANCELLED" ? "disabled" : ""}></td>
                <td><input type="checkbox" data-vol-cleanup="${escapeHtml(v.registrationId)}" ${v.verifiedCleanupCompleted ? "checked" : ""} ${v.status === "CANCELLED" ? "disabled" : ""}></td>
                <td>
                    <button type="button" class="btn btn-sm btn-primary" data-verify-vol="${escapeHtml(v.registrationId)}" ${v.status === "CANCELLED" ? "disabled" : ""}>
                        Verify Attended
                    </button>
                </td>
            </tr>
        `).join("");

        volModalTableBody.querySelectorAll("[data-verify-vol]").forEach((btn) => {
            btn.addEventListener("click", async () => {
                const regId = Number(btn.dataset.verifyVol);
                const treesEl = volModalTableBody.querySelector(`[data-vol-trees="${regId}"]`);
                const cleanEl = volModalTableBody.querySelector(`[data-vol-cleanup="${regId}"]`);
                setButtonLoading(btn, true, "Saving...", "Verify Attended");
                try {
                    await adminService.verifyVolunteer(regId, {
                        attended: true,
                        verifiedTreesPlanted: Number(treesEl?.value || 0),
                        verifiedCleanupCompleted: Boolean(cleanEl?.checked),
                        impactNotes: "Verified by race administrator"
                    });
                    showAlert(volModalAlert, "success", `Verified volunteer participation #${regId}.`);
                    await openVolunteersModal(act);
                    await loadAdminData();
                } catch (error) {
                    showAlert(volModalAlert, "error", error.message);
                } finally {
                    setButtonLoading(btn, false, "Saving...", "Verify Attended");
                }
            });
        });
    } catch (error) {
        showAlert(volModalAlert, "error", error.message);
    }
}

function openEditEventModal(ev) {
    clearAlert(editEventAlert);
    ["editEvTitle", "editEvStartDate", "editEvEndDate", "editEvDistances", "editEvDescription"].forEach((id) => {
        setFieldError(id, "");
    });
    editEventId.value = ev.id;
    editEvTitle.value = ev.title || "";
    editEvSubtitle.value = ev.subtitle || "";
    editEvStartDate.value = ev.startDate || "";
    editEvEndDate.value = ev.endDate || "";
    editEvStatus.value = ev.status || "OPEN";
    editEvDescription.value = ev.description || "";
    const selectedSet = new Set(ev.distances || []);
    document.querySelectorAll('input[name="editEvDistances"]').forEach((box) => {
        box.checked = selectedSet.has(box.value);
    });
    openModal(editEventModal);
}

function openDeleteEventModal(ev) {
    clearAlert(deleteEventAlert);
    deleteEventId.value = ev.id;
    deleteEventConfirmText.textContent = `Are you sure you want to delete "${ev.title}"? This permanently removes the event and its ${ev.participantsCount ?? 0} linked registration(s), submissions, and certificates.`;
    openModal(deleteEventModal);
}

async function handleReviewDecision(decision) {
    clearAlert(reviewModalAlert);
    const id = Number(reviewSubmissionId.value);
    const note = reviewNoteInput.value.trim();

    if (decision === "REJECTED" && note.length < 5) {
        setFieldError("reviewNoteInput", "Provide a rejection reason (minimum 5 characters).");
        return;
    }
    setFieldError("reviewNoteInput", "");

    approveRunBtn.disabled = true;
    rejectRunBtn.disabled = true;
    try {
        await adminService.reviewSubmission(id, { decision, note });
        showAlert(
            reviewModalAlert,
            "success",
            decision === "APPROVED"
                ? `Submission #${id} approved and completion certificate issued!`
                : `Submission #${id} rejected with feedback.`
        );
        await loadAdminData();
        window.setTimeout(() => closeModal(reviewModal), 650);
    } catch (error) {
        if (error.status === 403) {
            renderForbiddenPanel(adminContent, error.message);
            return;
        }
        showAlert(reviewModalAlert, "error", error.message);
    } finally {
        approveRunBtn.disabled = false;
        rejectRunBtn.disabled = false;
    }
}

async function loadAdminData() {
    clearAlert(adminAlert);
    setButtonLoading(refreshAdminBtn, true, "Refreshing...", "Refresh Live Data");
    submissionsBody.innerHTML = `<tr><td colspan="6" style="text-align:center; padding:1.25rem;">Loading submissions...</td></tr>`;
    try {
        const [statsRes, subRes, evRes, partRes, regRes, certRes, boardRes, catRes, commActRes] = await Promise.all([
            adminService.getStats(),
            adminService.listSubmissions(),
            eventService.listEvents(),
            adminService.listParticipants(),
            adminService.listRegistrations(),
            adminService.listCertificates(),
            leaderboardService.getVerifiedLeaderboard(),
            communityService.listCategories(),
            communityService.listActivities()
        ]);
        overviewStats = statsRes || null;
        allSubmissions = subRes || [];
        allEvents = evRes || [];
        allParticipants = partRes || [];
        allRegistrations = regRes || [];
        allCertificates = certRes || [];
        allLeaderboardEntries = boardRes?.entries || [];
        allCommunityCategories = catRes || [];
        allCommunityActivities = commActRes || [];

        populateEventFilterDropdowns();
        renderOverviewAndStats();
        renderSubmissions();
        renderManagedEvents();
        renderParticipants();
        renderRegistrations();
        renderFullLeaderboard();
        renderCertificates();
        renderCommunityManagement();
        await loadAndRenderRunSafeAdmin(allParticipants, {
            onOpenSubmissionReview: (submissionId) => {
                const sub = allSubmissions.find((s) => s.id === submissionId);
                if (sub && typeof openReviewModal === "function") {
                    openReviewModal(sub);
                }
            }
        });
    } catch (error) {
        if (error.status === 401) {
            renderUnauthorizedPanel(adminContent, "Sign in with an administrator account to access this console.");
            return;
        }
        if (error.status === 403) {
            renderForbiddenPanel(adminContent, "Participants cannot access administrator functionality.");
            return;
        }
        showAlert(adminAlert, "error", error.message);
    } finally {
        setButtonLoading(refreshAdminBtn, false, "Refreshing...", "Refresh Live Data");
    }
}

async function initAdminPage() {
    if (!getAuthToken()) {
        renderUnauthorizedPanel(adminGateContainer, "Sign in with an administrator account to access this console.");
        return;
    }

    try {
        const currentUser = await authService.getCurrentUser();
        syncAuthNavigation();
        if (!currentUser || currentUser.role !== "ADMIN") {
            renderForbiddenPanel(
                adminGateContainer,
                "Your account has role PARTICIPANT. Administrator privileges are required."
            );
            return;
        }

        if (sidebarAdminName) sidebarAdminName.textContent = currentUser.fullName || "Race Administrator";
        if (sidebarAdminEmail) sidebarAdminEmail.textContent = currentUser.email || "";
        if (profileAdminName) profileAdminName.textContent = currentUser.fullName || "—";
        if (profileAdminEmail) profileAdminEmail.textContent = currentUser.email || "—";
        if (profileAdminRole) profileAdminRole.textContent = currentUser.role || "ADMIN";
        if (profileAdminJoined) profileAdminJoined.textContent = currentUser.joinedDate || "—";

        adminGateContainer.classList.add("hidden");
        adminContent.classList.remove("hidden");
        switchAdminSection(activeSection);
        await loadAdminData();
    } catch (error) {
        if (error.status === 401) {
            renderUnauthorizedPanel(adminGateContainer, "Your session expired. Sign in with an ADMIN account.");
            return;
        }
        if (error.status === 403) {
            renderForbiddenPanel(adminGateContainer, error.message);
            return;
        }
        adminGateContainer.classList.add("hidden");
        adminContent.classList.remove("hidden");
        showAlert(adminAlert, "error", error.message);
    }
}

sidebarNavButtons.forEach((btn) => {
    btn.addEventListener("click", () => switchAdminSection(btn.dataset.adminSection));
});
document.querySelectorAll("[data-jump-section]").forEach((btn) => {
    btn.addEventListener("click", () => switchAdminSection(btn.dataset.jumpSection));
});

tabButtons.forEach((btn) => {
    btn.addEventListener("click", () => {
        tabButtons.forEach((b) => b.classList.remove("is-active"));
        btn.classList.add("is-active");
        activeStatusFilter = btn.dataset.statusTab || "";
        renderSubmissions();
    });
});

participantSearchInput?.addEventListener("input", renderParticipants);
regEventFilterSelect?.addEventListener("change", renderRegistrations);
adminBoardEventFilter?.addEventListener("change", renderFullLeaderboard);
adminBoardCategoryFilter?.addEventListener("change", renderFullLeaderboard);
refreshAdminBtn?.addEventListener("click", loadAdminData);
sidebarLogoutBtn?.addEventListener("click", performLogout);
profileLogoutBtn?.addEventListener("click", performLogout);

approveRunBtn?.addEventListener("click", () => handleReviewDecision("APPROVED"));
rejectRunBtn?.addEventListener("click", () => handleReviewDecision("REJECTED"));
closeReviewModalBtn?.addEventListener("click", () => closeModal(reviewModal));
reviewModal?.addEventListener("click", (e) => {
    if (e.target === reviewModal) closeModal(reviewModal);
});

[closeEditEventModalBtn, cancelEditEventBtn].forEach((b) => b?.addEventListener("click", () => closeModal(editEventModal)));
editEventModal?.addEventListener("click", (e) => {
    if (e.target === editEventModal) closeModal(editEventModal);
});

[closeDeleteEventModalBtn, cancelDeleteEventBtn].forEach((b) => b?.addEventListener("click", () => closeModal(deleteEventModal)));
deleteEventModal?.addEventListener("click", (e) => {
    if (e.target === deleteEventModal) closeModal(deleteEventModal);
});

document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
        closeModal(reviewModal);
        closeModal(editEventModal);
        closeModal(deleteEventModal);
        closeModal(communityVolunteersModal);
        closeModal(communityImpactModal);
    }
});

closeVolModalBtn?.addEventListener("click", () => closeModal(communityVolunteersModal));
communityVolunteersModal?.addEventListener("click", (e) => {
    if (e.target === communityVolunteersModal) closeModal(communityVolunteersModal);
});

[closeImpactModalBtn, cancelImpactModalBtn].forEach((b) => b?.addEventListener("click", () => closeModal(communityImpactModal)));
communityImpactModal?.addEventListener("click", (e) => {
    if (e.target === communityImpactModal) closeModal(communityImpactModal);
});

exportVolunteersCsvBtn?.addEventListener("click", () => {
    if (!currentVolunteersList.length) return;
    const header = ["RegistrationId", "Name", "Email", "Status", "VerifiedTrees", "CleanupVerified"];
    const rows = currentVolunteersList.map((v) => [
        v.registrationId,
        `"${String(v.participantName || "").replaceAll('"', '""')}"`,
        `"${String(v.participantEmail || "").replaceAll('"', '""')}"`,
        v.status,
        v.verifiedTreesPlanted ?? 0,
        v.verifiedCleanupCompleted ? "YES" : "NO"
    ]);
    const csv = [header.join(","), ...rows.map((r) => r.join(","))].join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `volunteers-activity-${currentVolunteersActivity?.id || "export"}.csv`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
});

function resetCommunityForm() {
    adminCommunityForm?.reset();
    if (commEditId) commEditId.value = "";
    if (commFormTitle) commFormTitle.textContent = "Create Community Activity";
    if (saveCommActivityBtn) saveCommActivityBtn.textContent = "Publish Community Activity";
    resetCommFormBtn?.classList.add("hidden");
}

resetCommFormBtn?.addEventListener("click", resetCommunityForm);

adminCommunityForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert(commAdminFormAlert);
    const payload = {
        categoryId: Number(commCatSelect.value),
        title: commActTitle.value.trim(),
        activityDate: commActDate.value,
        startTime: commActTime.value.trim(),
        location: commActLocation.value.trim(),
        waterBodyName: commWaterBody.value.trim(),
        meetingPoint: commMeetingPoint.value.trim(),
        organizerName: commOrganizer.value.trim(),
        organizerContact: commContact.value.trim(),
        maxCapacity: Number(commCapacity.value),
        featured: Boolean(commFeaturedCheck.checked),
        safetyInstructions: commSafety.value.trim(),
        description: commDesc.value.trim()
    };

    if (!payload.categoryId || payload.title.length < 3 || !payload.activityDate || payload.description.length < 10) {
        showAlert(commAdminFormAlert, "error", "Fill in category, title (3+ chars), date, location, organizer, and description (10+ chars).");
        return;
    }

    setButtonLoading(saveCommActivityBtn, true, "Saving...", commEditId.value ? "Save Activity Changes" : "Publish Community Activity");
    try {
        const saved = commEditId.value
            ? await adminService.updateCommunityActivity(Number(commEditId.value), payload)
            : await adminService.createCommunityActivity(payload);
        if (commImageInput.files?.[0]) {
            await adminService.uploadCommunityImage(saved.id, commImageInput.files[0]);
        }
        showAlert(commAdminFormAlert, "success", `Saved community activity "${saved.title}".`);
        resetCommunityForm();
        await loadAdminData();
    } catch (error) {
        showAlert(commAdminFormAlert, "error", error.message);
    } finally {
        setButtonLoading(saveCommActivityBtn, false, "Saving...", commEditId.value ? "Save Activity Changes" : "Publish Community Activity");
    }
});

recordImpactForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    clearAlert(impactModalAlert);
    const id = Number(impactActivityId.value);
    setButtonLoading(saveImpactBtn, true, "Saving...", "Save Verified Impact");
    try {
        await adminService.recordCommunityImpact(id, {
            treesPlanted: Number(impactTreesInput.value || 0),
            wasteCollectedKg: Number(impactWasteInput.value || 0),
            volunteerHours: Number(impactHoursInput.value || 0),
            notes: impactNotesInput.value.trim(),
            markCompleted: Boolean(impactCompleteCheck.checked)
        });
        closeModal(communityImpactModal);
        showAlert(adminAlert, "success", `Recorded verified environmental impact for activity #${id}.`);
        await loadAdminData();
    } catch (error) {
        showAlert(impactModalAlert, "error", error.message);
    } finally {
        setButtonLoading(saveImpactBtn, false, "Saving...", "Save Verified Impact");
    }
});

createEventForm?.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearAlert(createEventAlert);

    const payload = {
        title: document.getElementById("evTitle").value.trim(),
        subtitle: document.getElementById("evSubtitle").value.trim(),
        startDate: document.getElementById("evStartDate").value,
        endDate: document.getElementById("evEndDate").value,
        description: document.getElementById("evDescription").value.trim(),
        distances: Array.from(document.querySelectorAll('input[name="evDistances"]:checked')).map((c) => c.value)
    };

    const valid = validateEventFields({
        ...payload,
        ids: {
            title: "evTitle",
            startDate: "evStartDate",
            endDate: "evEndDate",
            distances: "evDistances",
            description: "evDescription"
        }
    });
    if (!valid) return;

    setButtonLoading(createEventBtn, true, "Publishing...", "Publish Virtual Event");
    try {
        await adminService.createEvent(payload);
        showAlert(createEventAlert, "success", `Published "${payload.title}" to MySQL!`);
        createEventForm.reset();
        await loadAdminData();
    } catch (error) {
        applyBackendValidationErrors(error.validationErrors, {
            title: "evTitle",
            startDate: "evStartDate",
            endDate: "evEndDate",
            description: "evDescription"
        });
        showAlert(createEventAlert, "error", error.message);
    } finally {
        setButtonLoading(createEventBtn, false, "Publishing...", "Publish Virtual Event");
    }
});

editEventForm?.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearAlert(editEventAlert);
    const id = Number(editEventId.value);
    const payload = {
        title: editEvTitle.value.trim(),
        subtitle: editEvSubtitle.value.trim(),
        startDate: editEvStartDate.value,
        endDate: editEvEndDate.value,
        status: editEvStatus.value,
        description: editEvDescription.value.trim(),
        distances: Array.from(document.querySelectorAll('input[name="editEvDistances"]:checked')).map((c) => c.value)
    };

    const valid = validateEventFields({
        ...payload,
        ids: {
            title: "editEvTitle",
            startDate: "editEvStartDate",
            endDate: "editEvEndDate",
            distances: "editEvDistances",
            description: "editEvDescription"
        }
    });
    if (!valid) return;

    setButtonLoading(saveEditEventBtn, true, "Saving...", "Save Changes");
    try {
        await adminService.updateEvent(id, payload);
        showAlert(adminAlert, "success", `Updated event "${payload.title}" successfully.`);
        closeModal(editEventModal);
        await loadAdminData();
    } catch (error) {
        applyBackendValidationErrors(error.validationErrors, {
            title: "editEvTitle",
            startDate: "editEvStartDate",
            endDate: "editEvEndDate",
            description: "editEvDescription"
        });
        showAlert(editEventAlert, "error", error.message);
    } finally {
        setButtonLoading(saveEditEventBtn, false, "Saving...", "Save Changes");
    }
});

confirmDeleteEventBtn?.addEventListener("click", async () => {
    clearAlert(deleteEventAlert);
    const id = Number(deleteEventId.value);
    setButtonLoading(confirmDeleteEventBtn, true, "Deleting...", "Delete Event");
    try {
        await adminService.deleteEvent(id);
        closeModal(deleteEventModal);
        showAlert(adminAlert, "success", `Deleted event #${id}.`);
        await loadAdminData();
    } catch (error) {
        showAlert(deleteEventAlert, "error", error.message);
    } finally {
        setButtonLoading(confirmDeleteEventBtn, false, "Deleting...", "Delete Event");
    }
});

bindRunSafeAdminEvents({ onReload: loadAdminData });
initSharedLayout();
initAdminPage();
