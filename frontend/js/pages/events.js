import { getAuthToken } from "../config.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { eventService } from "../services/event-service.js";
import { initScrollReveals } from "../ui/animations.js";
import {
    clearAlert,
    closeModal,
    escapeHtml,
    getEventCoverImage,
    initSharedLayout,
    openModal,
    renderBackendOfflineBanner,
    setButtonLoading,
    setFieldError,
    showAlert,
    statusBadgeClass
} from "../ui/layout.js";

const eventsGrid = document.getElementById("eventsGrid");
const eventsOfflineBanner = document.getElementById("eventsOfflineBanner");
const eventsAlert = document.getElementById("eventsAlert");
const searchInput = document.getElementById("eventSearchInput");
const statusFilter = document.getElementById("eventStatusFilter");
const distanceFilter = document.getElementById("eventDistanceFilter");
const resetBtn = document.getElementById("resetEventFiltersBtn");

const detailModal = document.getElementById("eventDetailModal");
const detailEventTitle = document.getElementById("detailEventTitle");
const detailEventImage = document.getElementById("detailEventImage");
const detailEventStatus = document.getElementById("detailEventStatus");
const detailEventParticipants = document.getElementById("detailEventParticipants");
const detailEventDates = document.getElementById("detailEventDates");
const detailEventDescription = document.getElementById("detailEventDescription");
const detailEventDistances = document.getElementById("detailEventDistances");
const detailRegisterBtn = document.getElementById("detailRegisterBtn");
const closeDetailModalBtn = document.getElementById("closeDetailModalBtn");
const closeDetailFooterBtn = document.getElementById("closeDetailFooterBtn");

const regModal = document.getElementById("eventRegisterModal");
const closeRegModalBtn = document.getElementById("closeRegModalBtn");
const cancelRegModalBtn = document.getElementById("cancelRegModalBtn");
const regForm = document.getElementById("eventRegistrationForm");
const regModalAlert = document.getElementById("regModalAlert");
const modalEventId = document.getElementById("modalEventId");
const modalEventTitle = document.getElementById("modalEventTitle");
const modalEventSummary = document.getElementById("modalEventSummary");
const modalDistanceSelect = document.getElementById("modalDistanceSelect");
const confirmRegBtn = document.getElementById("confirmRegBtn");
const regModalLoginLink = document.getElementById("regModalLoginLink");
const regModalRetryBtn = document.getElementById("regModalRetryBtn");

let allEvents = [];
let isDemoMode = false;
let activeDetailEvent = null;
let activeRegEvent = null;
let isSubmittingRegistration = false;

function renderEvents() {
    const query = searchInput.value.trim().toLowerCase();
    const status = statusFilter.value;
    const distance = distanceFilter.value;

    const filtered = allEvents.filter((ev) => {
        const matchesQuery =
            !query ||
            ev.title.toLowerCase().includes(query) ||
            (ev.subtitle || "").toLowerCase().includes(query) ||
            (ev.description || "").toLowerCase().includes(query);
        const matchesStatus = !status || ev.status === status;
        const matchesDistance = !distance || (ev.distances || []).includes(distance);
        return matchesQuery && matchesStatus && matchesDistance;
    });

    if (!filtered.length) {
        eventsGrid.innerHTML = `
            <div class="card" style="grid-column: 1 / -1; text-align: center;">
                <h3>No Virtual Events Found</h3>
                <p class="section-sub">Try clearing filters or check back when new events are published.</p>
            </div>
        `;
        return;
    }

    eventsGrid.innerHTML = filtered.map((ev, idx) => {
        const isClosed = ev.status === "CLOSED";
        return `
            <article class="event-card" data-reveal data-reveal-delay="${(idx % 3) * 80}">
                <div class="event-media">
                    <img src="${escapeHtml(ev.image || getEventCoverImage(ev))}" alt="${escapeHtml(ev.title)}" loading="lazy">
                    <div class="event-media-overlay">
                        <div class="event-media-top">
                            <span class="badge ${statusBadgeClass(ev.status)}">${escapeHtml(ev.status)}</span>
                            ${isDemoMode ? `<span class="badge badge-demo">DEMO DATA</span>` : `<span class="badge badge-info">${ev.participantsCount ?? 0} runners</span>`}
                        </div>
                        <h3>${escapeHtml(ev.title)}</h3>
                    </div>
                </div>
                <div class="event-body">
                    <p class="event-desc">${escapeHtml(ev.description)}</p>
                    <div class="event-meta">
                        <div><strong>Deadline:</strong><br>${escapeHtml(ev.endDate)}</div>
                        <div><strong>Participants:</strong><br>${ev.participantsCount ?? 0}</div>
                    </div>
                    <div class="distance-pills">
                        ${(ev.distances || []).map((d) => `<span class="distance-chip">${escapeHtml(d)}</span>`).join("")}
                    </div>
                    <div class="event-footer">
                        <button type="button" class="btn btn-outline btn-sm" data-detail-event="${escapeHtml(ev.id)}">
                            Details
                        </button>
                        <button
                            type="button"
                            class="btn btn-primary btn-sm"
                            style="flex: 1;"
                            data-register-event="${escapeHtml(ev.id)}"
                            ${isClosed ? "disabled" : ""}>
                            ${isClosed ? "Closed" : "Register"}
                        </button>
                    </div>
                </div>
            </article>
        `;
    }).join("");

    eventsGrid.querySelectorAll("[data-detail-event]").forEach((button) => {
        button.addEventListener("click", () => {
            const eventObj = allEvents.find((item) => String(item.id) === button.dataset.detailEvent);
            if (eventObj) openDetailModal(eventObj);
        });
    });

    eventsGrid.querySelectorAll("[data-register-event]").forEach((button) => {
        button.addEventListener("click", () => {
            const eventObj = allEvents.find((item) => String(item.id) === button.dataset.registerEvent);
            if (eventObj) openRegistrationModal(eventObj);
        });
    });

    initScrollReveals(eventsGrid);
}

function openDetailModal(ev) {
    activeDetailEvent = ev;
    detailEventTitle.textContent = ev.title;
    detailEventImage.src = ev.image || getEventCoverImage(ev);
    detailEventStatus.textContent = ev.status;
    detailEventStatus.className = `badge ${statusBadgeClass(ev.status)}`;
    detailEventParticipants.textContent = `${ev.participantsCount ?? 0} participants`;
    detailEventDates.textContent = `${ev.startDate} → ${ev.endDate}`;
    detailEventDescription.textContent = ev.description;
    detailEventDistances.innerHTML = (ev.distances || [])
        .map((d) => `<span class="distance-chip">${escapeHtml(d)}</span>`)
        .join("");

    detailRegisterBtn.disabled = ev.status === "CLOSED";
    detailRegisterBtn.textContent = ev.status === "CLOSED" ? "Registration Closed" : "Select Distance & Register";
    openModal(detailModal);
}

function openRegistrationModal(ev) {
    activeRegEvent = ev;
    clearAlert(regModalAlert);
    setFieldError("modalDistanceSelect", "");
    modalEventId.value = ev.id;
    modalEventTitle.textContent = ev.title;
    modalEventSummary.textContent = `Registration deadline: ${ev.endDate}. Select your official running distance tier.`;

    modalDistanceSelect.innerHTML = `<option value="">-- Choose a distance --</option>` +
        (ev.distances || []).map((d) => `<option value="${escapeHtml(d)}">${escapeHtml(d)}</option>`).join("");

    syncRegistrationModalState();
    openModal(regModal);
}

function syncRegistrationModalState() {
    const hasToken = Boolean(getAuthToken());

    regModalLoginLink.classList.add("hidden");
    regModalRetryBtn.classList.add("hidden");

    if (isDemoMode) {
        confirmRegBtn.disabled = true;
        confirmRegBtn.textContent = "Backend Offline";
        regModalRetryBtn.classList.remove("hidden");
        showAlert(
            regModalAlert,
            "warn",
            "Spring Boot backend (:8080) is offline. Confirmation is disabled because registrations must be saved to MySQL."
        );
        return;
    }

    if (!hasToken) {
        confirmRegBtn.disabled = true;
        confirmRegBtn.textContent = "Sign In Required";
        regModalLoginLink.href = `login.html?next=${encodeURIComponent(`events.html?eventId=${modalEventId.value}`)}`;
        regModalLoginLink.classList.remove("hidden");
        showAlert(
            regModalAlert,
            "warn",
            "Sign in with your participant account before confirming event registration."
        );
        return;
    }

    confirmRegBtn.disabled = false;
    confirmRegBtn.textContent = "Confirm Registration";
}

function closeDetailModal() {
    closeModal(detailModal);
}

function closeRegistrationModal() {
    closeModal(regModal);
}

async function loadEvents() {
    clearAlert(eventsAlert);
    eventsOfflineBanner.classList.add("hidden");
    try {
        allEvents = (await eventService.listEvents()) || [];
        isDemoMode = false;
        renderEvents();

        const preselectId = new URLSearchParams(window.location.search).get("eventId");
        if (preselectId) {
            const found = allEvents.find((ev) => String(ev.id) === preselectId && ev.status !== "CLOSED");
            if (found) openRegistrationModal(found);
        }
    } catch (error) {
        if (error.status === 0) {
            isDemoMode = true;
            allEvents = PREVIEW_DATA.events;
            renderBackendOfflineBanner(eventsOfflineBanner, loadEvents);
            renderEvents();
            return;
        }
        showAlert(eventsAlert, "error", error.message);
        eventsGrid.innerHTML = "";
    }
}

regForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    if (isSubmittingRegistration) return;
    clearAlert(regModalAlert);

    const eventId = Number(modalEventId.value);
    if (!eventId || !activeRegEvent) {
        showAlert(regModalAlert, "error", "Please select a valid running event.");
        return;
    }

    if (isDemoMode) {
        syncRegistrationModalState();
        return;
    }

    if (!getAuthToken()) {
        syncRegistrationModalState();
        return;
    }

    const selectedDistance = modalDistanceSelect.value;
    if (!selectedDistance) {
        setFieldError("modalDistanceSelect", "Please choose a running distance category.");
        modalDistanceSelect.focus();
        return;
    }
    setFieldError("modalDistanceSelect", "");

    isSubmittingRegistration = true;
    setButtonLoading(confirmRegBtn, true, "Registering...", "Confirm Registration");
    try {
        const registration = await eventService.registerForEvent({
            eventId,
            selectedDistance
        });
        showAlert(
            regModalAlert,
            "success",
            `Confirmed! Enrolled in ${registration.eventTitle || activeRegEvent.title} (${registration.selectedDistance || selectedDistance}). Redirecting to your dashboard...`
        );
        confirmRegBtn.disabled = true;
        window.setTimeout(() => {
            window.location.href = "dashboard.html";
        }, 900);
    } catch (error) {
        if (error.status === 0) {
            isDemoMode = true;
            syncRegistrationModalState();
            return;
        }
        if (error.status === 401) {
            syncRegistrationModalState();
            return;
        }
        showAlert(regModalAlert, "error", error.message);
        setButtonLoading(confirmRegBtn, false, "Registering...", "Confirm Registration");
    } finally {
        isSubmittingRegistration = false;
    }
});

modalDistanceSelect.addEventListener("change", () => {
    if (modalDistanceSelect.value) {
        setFieldError("modalDistanceSelect", "");
    }
});

regModalRetryBtn.addEventListener("click", async () => {
    setButtonLoading(regModalRetryBtn, true, "Checking...", "Retry Backend");
    await loadEvents();
    syncRegistrationModalState();
    setButtonLoading(regModalRetryBtn, false, "Checking...", "Retry Backend");
});

detailRegisterBtn.addEventListener("click", () => {
    closeDetailModal();
    if (activeDetailEvent) openRegistrationModal(activeDetailEvent);
});

[searchInput, statusFilter, distanceFilter].forEach((el) => {
    el.addEventListener("input", renderEvents);
    el.addEventListener("change", renderEvents);
});

resetBtn.addEventListener("click", () => {
    searchInput.value = "";
    statusFilter.value = "";
    distanceFilter.value = "";
    renderEvents();
});

[closeDetailModalBtn, closeDetailFooterBtn].forEach((b) => b.addEventListener("click", closeDetailModal));
detailModal.addEventListener("click", (e) => {
    if (e.target === detailModal) closeDetailModal();
});

[closeRegModalBtn, cancelRegModalBtn].forEach((b) => b.addEventListener("click", closeRegistrationModal));
regModal.addEventListener("click", (e) => {
    if (e.target === regModal) closeRegistrationModal();
});

document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
        closeDetailModal();
        closeRegistrationModal();
    }
});

initSharedLayout();
loadEvents();
