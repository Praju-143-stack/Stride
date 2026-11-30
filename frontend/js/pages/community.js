import { getAuthToken, resolveBackendAssetUrl } from "../config.js";
import { communityService } from "../services/community-service.js";
import {
    clearAlert,
    closeModal,
    escapeHtml,
    initSharedLayout,
    openModal,
    setButtonLoading,
    showAlert,
    statusBadgeClass
} from "../ui/layout.js";

const alertBox = document.getElementById("communityAlert");
const searchInput = document.getElementById("commSearchInput");
const categorySelect = document.getElementById("commCategorySelect");
const locationInput = document.getElementById("commLocationInput");
const dateInput = document.getElementById("commDateInput");
const statusSelect = document.getElementById("commStatusSelect");
const resetBtn = document.getElementById("resetCommFiltersBtn");
const sortNearbyBtn = document.getElementById("sortNearbyBtn");
const nearbyLocationNote = document.getElementById("nearbyLocationNote");

const featuredSection = document.getElementById("featuredCommunitySection");
const featuredGrid = document.getElementById("featuredCommunityGrid");
const activitiesGrid = document.getElementById("communityActivitiesGrid");
const countBadge = document.getElementById("communityCountBadge");

const detailModal = document.getElementById("communityDetailModal");
const closeCommModalBtn = document.getElementById("closeCommModalBtn");
const closeCommFooterBtn = document.getElementById("closeCommFooterBtn");
const commModalAlert = document.getElementById("commModalAlert");
const commModalTitle = document.getElementById("commModalTitle");
const commModalImage = document.getElementById("commModalImage");
const commModalCategory = document.getElementById("commModalCategory");
const commModalStatus = document.getElementById("commModalStatus");
const commModalSlots = document.getElementById("commModalSlots");
const commModalDesc = document.getElementById("commModalDesc");
const commModalDateTime = document.getElementById("commModalDateTime");
const commModalLocation = document.getElementById("commModalLocation");
const commModalWaterBodyWrap = document.getElementById("commModalWaterBodyWrap");
const commModalWaterBody = document.getElementById("commModalWaterBody");
const commModalMeetingPoint = document.getElementById("commModalMeetingPoint");
const commModalOrganizer = document.getElementById("commModalOrganizer");
const commModalContact = document.getElementById("commModalContact");
const commModalSafetyBox = document.getElementById("commModalSafetyBox");
const commModalSafetyText = document.getElementById("commModalSafetyText");
const commModalImpactBox = document.getElementById("commModalImpactBox");
const commModalCancelBtn = document.getElementById("commModalCancelBtn");
const commModalJoinBtn = document.getElementById("commModalJoinBtn");

let categories = [];
let activities = [];
let myRegisteredActivityIds = new Set();
let activeActivity = null;
let userCoords = null;

function resolveActivityImage(act) {
    if (act.imageUrl) return resolveBackendAssetUrl(act.imageUrl);
    if (act.categoryCode === "RIVER_CLEANING" || act.categoryCode === "LAKE_CLEANING") {
        return "assets/images/event-coastal.jpg";
    }
    return "assets/images/event-trail.jpg";
}

function buildActivityCard(act) {
    const isJoined = myRegisteredActivityIds.has(act.id);
    const isFull = act.availableSlots <= 0;
    const isClosed = act.status === "COMPLETED" || act.status === "CANCELLED";

    let actionLabel = "Join Activity";
    if (isJoined) actionLabel = "Registered";
    else if (isClosed) actionLabel = act.status;
    else if (isFull) actionLabel = "Full";

    return `
        <article class="event-card">
            <div class="event-media">
                <img src="${escapeHtml(resolveActivityImage(act))}" alt="${escapeHtml(act.title)}" loading="lazy">
                <div class="event-media-overlay">
                    <div class="event-media-top">
                        <span class="badge badge-eco">${escapeHtml(act.categoryName)}</span>
                        <span class="badge ${statusBadgeClass(act.status === "OPEN" ? "OPEN" : act.status === "COMPLETED" ? "APPROVED" : "PENDING")}">${escapeHtml(act.status)}</span>
                    </div>
                    <h3>${escapeHtml(act.title)}</h3>
                </div>
            </div>
            <div class="event-body">
                <p class="event-desc">${escapeHtml(act.description)}</p>
                <div class="event-meta">
                    <div><strong>When</strong><br>${escapeHtml(act.activityDate)} · ${escapeHtml(act.startTime)}</div>
                    <div><strong>Location</strong><br>${escapeHtml(act.location)}${act.distanceFromUserKm != null ? ` (${act.distanceFromUserKm} km away)` : ""}</div>
                    <div><strong>Organizer</strong><br>${escapeHtml(act.organizerName)}</div>
                    <div><strong>Slots</strong><br>${act.availableSlots} / ${act.maxCapacity} open (${act.registeredCount} joined)</div>
                </div>
                ${
                    act.safetyInstructions
                        ? `<div class="badge badge-eco" style="margin-bottom: 0.75rem;">Safety briefing included</div>`
                        : ""
                }
                <div class="event-footer">
                    <button type="button" class="btn btn-outline btn-sm" data-open-activity="${escapeHtml(act.id)}">Details</button>
                    ${
                        isJoined && act.status !== "COMPLETED"
                            ? `<button type="button" class="btn btn-danger btn-sm" style="flex:1;" data-cancel-activity="${escapeHtml(act.id)}">Cancel Spot</button>`
                            : `<button type="button" class="btn btn-primary btn-sm" style="flex:1;" data-join-activity="${escapeHtml(act.id)}" ${isJoined || isFull || isClosed ? "disabled" : ""}>${escapeHtml(actionLabel)}</button>`
                    }
                </div>
            </div>
        </article>
    `;
}

function bindCardEvents(container) {
    container.querySelectorAll("[data-open-activity]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const act = activities.find((a) => String(a.id) === btn.dataset.openActivity);
            if (act) openActivityDetailModal(act);
        });
    });

    container.querySelectorAll("[data-join-activity]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await handleJoin(Number(btn.dataset.joinActivity), btn);
        });
    });

    container.querySelectorAll("[data-cancel-activity]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await handleCancel(Number(btn.dataset.cancelActivity), btn);
        });
    });
}

function renderActivities() {
    const featured = activities.filter((a) => a.featured).slice(0, 3);
    featuredSection.classList.toggle("hidden", featured.length === 0);
    featuredGrid.innerHTML = featured.map(buildActivityCard).join("");
    bindCardEvents(featuredGrid);

    countBadge.textContent = `${activities.length} activit${activities.length === 1 ? "y" : "ies"}`;
    if (!activities.length) {
        activitiesGrid.innerHTML = `
            <div class="card" style="grid-column: 1 / -1; text-align: center;">
                <h3>No Community Activities Found</h3>
                <p class="section-sub">Adjust filters or check back when administrators publish new drives.</p>
            </div>
        `;
        return;
    }

    activitiesGrid.innerHTML = activities.map(buildActivityCard).join("");
    bindCardEvents(activitiesGrid);
}

function openActivityDetailModal(act) {
    activeActivity = act;
    clearAlert(commModalAlert);
    commModalTitle.textContent = act.title;
    commModalImage.src = resolveActivityImage(act);
    commModalCategory.textContent = act.categoryName;
    commModalStatus.textContent = act.status;
    commModalSlots.textContent = `${act.availableSlots} of ${act.maxCapacity} slots left (${act.registeredCount} registered)`;
    commModalDesc.textContent = act.description;
    commModalDateTime.textContent = `${act.activityDate} at ${act.startTime}`;
    commModalLocation.textContent = act.location;
    commModalMeetingPoint.textContent = act.meetingPoint || "Confirmed upon registration";
    commModalOrganizer.textContent = act.organizerName;
    commModalContact.textContent = act.organizerContact;

    if (act.waterBodyName) {
        commModalWaterBodyWrap.classList.remove("hidden");
        commModalWaterBody.textContent = act.waterBodyName;
    } else {
        commModalWaterBodyWrap.classList.add("hidden");
    }

    if (act.safetyInstructions) {
        commModalSafetyBox.classList.remove("hidden");
        commModalSafetyText.textContent = act.safetyInstructions;
    } else {
        commModalSafetyBox.classList.add("hidden");
    }

    if ((act.totalTreesPlanted || 0) > 0 || Number(act.totalWasteCollectedKg || 0) > 0 || act.cleanupSummary) {
        commModalImpactBox.classList.remove("hidden");
        commModalImpactBox.textContent = `Verified Impact: ${act.totalTreesPlanted || 0} trees planted · ${Number(act.totalWasteCollectedKg || 0).toFixed(1)} kg waste collected.${act.cleanupSummary ? " " + act.cleanupSummary : ""}`;
    } else {
        commModalImpactBox.classList.add("hidden");
    }

    const isJoined = myRegisteredActivityIds.has(act.id);
    const isFull = act.availableSlots <= 0;
    const isClosed = act.status === "COMPLETED" || act.status === "CANCELLED";

    commModalCancelBtn.classList.toggle("hidden", !isJoined || act.status === "COMPLETED");
    commModalJoinBtn.classList.toggle("hidden", isJoined);
    commModalJoinBtn.disabled = isFull || isClosed;
    commModalJoinBtn.textContent = isClosed ? act.status : isFull ? "Slots Full" : "Join Activity";

    openModal(detailModal);
}

async function handleJoin(activityId, btn) {
    clearAlert(alertBox);
    if (!getAuthToken()) {
        window.location.href = `login.html?next=${encodeURIComponent(`community.html?activityId=${activityId}`)}`;
        return;
    }
    const prevText = btn?.textContent || "Join Activity";
    if (btn) setButtonLoading(btn, true, "Joining...", prevText);
    try {
        await communityService.register(activityId);
        showAlert(alertBox, "success", "Registered for community activity! Note: impact points are awarded only after Admin verification.");
        await loadActivities();
        if (activeActivity?.id === activityId) {
            const refreshed = activities.find((a) => a.id === activityId);
            if (refreshed) openActivityDetailModal(refreshed);
        }
    } catch (error) {
        showAlert(alertBox, "error", error.message);
        if (activeActivity?.id === activityId) showAlert(commModalAlert, "error", error.message);
    } finally {
        if (btn) setButtonLoading(btn, false, "Joining...", prevText);
    }
}

async function handleCancel(activityId, btn) {
    clearAlert(alertBox);
    const prevText = btn?.textContent || "Cancel";
    if (btn) setButtonLoading(btn, true, "Cancelling...", prevText);
    try {
        await communityService.cancel(activityId);
        showAlert(alertBox, "warn", "Volunteer registration cancelled.");
        await loadActivities();
        if (activeActivity?.id === activityId) {
            const refreshed = activities.find((a) => a.id === activityId);
            if (refreshed) openActivityDetailModal(refreshed);
        }
    } catch (error) {
        showAlert(alertBox, "error", error.message);
        if (activeActivity?.id === activityId) showAlert(commModalAlert, "error", error.message);
    } finally {
        if (btn) setButtonLoading(btn, false, "Cancelling...", prevText);
    }
}

async function loadCategories() {
    try {
        categories = (await communityService.listCategories()) || [];
        categorySelect.innerHTML = `<option value="">All Categories</option>` + categories
            .map((c) => `<option value="${escapeHtml(c.code)}">${escapeHtml(c.name)}</option>`)
            .join("");
    } catch (error) {
        showAlert(alertBox, "error", error.message);
    }
}

async function loadActivities() {
    clearAlert(alertBox);
    try {
        const requests = [
            communityService.listActivities({
                categoryCode: categorySelect.value,
                status: statusSelect.value,
                search: searchInput.value.trim(),
                location: locationInput.value.trim(),
                fromDate: dateInput.value,
                lat: userCoords?.lat ?? null,
                lng: userCoords?.lng ?? null
            })
        ];
        if (getAuthToken()) {
            requests.push(communityService.getMySummary().catch(() => null));
        }
        const [acts, mySummary] = await Promise.all(requests);
        activities = acts || [];
        myRegisteredActivityIds = new Set(
            (mySummary?.registrations || [])
                .filter((r) => r.status === "REGISTERED" || r.status === "ATTENDED")
                .map((r) => r.activityId)
        );
        renderActivities();

        const paramId = new URLSearchParams(window.location.search).get("activityId");
        if (paramId && !activeActivity) {
            const found = activities.find((a) => String(a.id) === paramId);
            if (found) openActivityDetailModal(found);
        }
    } catch (error) {
        showAlert(alertBox, "error", error.message);
        activitiesGrid.innerHTML = "";
    }
}

sortNearbyBtn?.addEventListener("click", () => {
    if (!("geolocation" in navigator)) {
        showAlert(alertBox, "warn", "Geolocation is not supported in this browser; use Location filter above.");
        return;
    }
    setButtonLoading(sortNearbyBtn, true, "Locating...", "Find Nearby Activities");
    navigator.geolocation.getCurrentPosition(
        async (pos) => {
            userCoords = { lat: pos.coords.latitude, lng: pos.coords.longitude };
            nearbyLocationNote.textContent = "Sorted by distance from your current location.";
            setButtonLoading(sortNearbyBtn, false, "Locating...", "Sorted Nearby ✓");
            await loadActivities();
        },
        () => {
            setButtonLoading(sortNearbyBtn, false, "Locating...", "Find Nearby Activities");
            showAlert(alertBox, "warn", "Location permission denied. Filter manually using the Location field.");
        },
        { timeout: 8000 }
    );
});

[searchInput, categorySelect, locationInput, dateInput, statusSelect].forEach((el) => {
    el?.addEventListener("input", loadActivities);
    el?.addEventListener("change", loadActivities);
});

resetBtn?.addEventListener("click", () => {
    searchInput.value = "";
    categorySelect.value = "";
    locationInput.value = "";
    dateInput.value = "";
    statusSelect.value = "";
    loadActivities();
});

commModalJoinBtn?.addEventListener("click", () => {
    if (activeActivity) handleJoin(activeActivity.id, commModalJoinBtn);
});
commModalCancelBtn?.addEventListener("click", () => {
    if (activeActivity) handleCancel(activeActivity.id, commModalCancelBtn);
});
[closeCommModalBtn, closeCommFooterBtn].forEach((b) => b?.addEventListener("click", () => closeModal(detailModal)));
detailModal?.addEventListener("click", (e) => {
    if (e.target === detailModal) closeModal(detailModal);
});
document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") closeModal(detailModal);
});

initSharedLayout();
await loadCategories();
await loadActivities();
