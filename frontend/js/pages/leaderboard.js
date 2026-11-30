import { getStoredUser } from "../config.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { leaderboardService } from "../services/leaderboard-service.js";
import { initScrollReveals } from "../ui/animations.js";
import {
    clearAlert,
    escapeHtml,
    getInitials,
    initSharedLayout,
    renderBackendOfflineBanner,
    showAlert
} from "../ui/layout.js";

const offlineBanner = document.getElementById("leaderboardOfflineBanner");
const alertBox = document.getElementById("leaderboardAlert");
const eventFilter = document.getElementById("boardEventFilter");
const categoryFilter = document.getElementById("boardCategoryFilter");
const resetBtn = document.getElementById("resetBoardFiltersBtn");
const podiumGrid = document.getElementById("podiumGrid");
const tableBody = document.getElementById("leaderboardTableBody");
const leaderboardSourceBadge = document.getElementById("leaderboardSourceBadge");

let eventsLoaded = false;

function isCurrentRunner(entry, isDemo) {
    const stored = getStoredUser();
    if (stored?.fullName && entry.runnerName?.toLowerCase() === stored.fullName.toLowerCase()) {
        return true;
    }
    return isDemo && entry.runnerName === PREVIEW_DATA.participant.fullName;
}

function renderPodium(entries, isDemo) {
    const top3 = entries.slice(0, 3);
    if (!top3.length) {
        podiumGrid.innerHTML = "";
        return;
    }

    podiumGrid.innerHTML = top3.map((entry, idx) => {
        const isMe = isCurrentRunner(entry, isDemo);
        return `
            <article class="podium-card ${idx === 0 ? "is-first" : ""}" data-reveal data-reveal-delay="${idx * 90}">
                <div style="display:flex; align-items:center; justify-content:space-between; margin-bottom:0.8rem;">
                    <span class="rank-circle">#${idx + 1}</span>
                    <div style="display:flex; align-items:center; gap:0.5rem;">
                        ${isMe ? `<span class="badge badge-demo">You</span>` : ""}
                        <span class="avatar-circle">${escapeHtml(getInitials(entry.runnerName))}</span>
                    </div>
                </div>
                <h3 style="margin: 0 0 0.2rem;">${escapeHtml(entry.runnerName)}</h3>
                <p class="section-sub" style="font-size: 0.83rem; margin-bottom: 0.85rem;">
                    ${escapeHtml(entry.city || "Virtual Runner")} · ${escapeHtml(entry.eventTitle)}
                </p>
                <div style="display: flex; justify-content: space-between; font-size: 0.88rem;">
                    <span><strong>${escapeHtml(entry.category)}</strong> (${Number(entry.distanceKm).toFixed(2)} km)</span>
                    <strong class="mono" style="color: var(--accent-orange);">${escapeHtml(entry.duration)}</strong>
                </div>
            </article>
        `;
    }).join("");
    initScrollReveals(podiumGrid);
}

function renderTable(entries, isDemo) {
    if (!entries.length) {
        tableBody.innerHTML = `
            <tr>
                <td colspan="9" style="text-align: center; padding: 1.5rem; color: var(--text-secondary);">
                    No verified leaderboard entries match the selected filters.
                </td>
            </tr>
        `;
        return;
    }

    tableBody.innerHTML = entries.map((entry, idx) => {
        const isMe = isCurrentRunner(entry, isDemo);
        return `
            <tr class="${isMe ? "is-current-user" : ""}">
                <td><strong>#${entry.rank ?? idx + 1}</strong></td>
                <td>
                    <div style="display:flex; align-items:center; gap:0.65rem;">
                        <span class="avatar-circle" style="width:30px; height:30px; font-size:0.74rem;">
                            ${escapeHtml(getInitials(entry.runnerName))}
                        </span>
                        <div>
                            <strong>${escapeHtml(entry.runnerName)}</strong>
                            ${isMe ? `<span class="badge badge-demo" style="margin-left:0.4rem;">You</span>` : ""}
                        </div>
                    </div>
                </td>
                <td>${escapeHtml(entry.city || "—")}</td>
                <td>${escapeHtml(entry.eventTitle)}</td>
                <td><span class="distance-chip">${escapeHtml(entry.category)}</span></td>
                <td class="mono">${Number(entry.distanceKm).toFixed(2)} km</td>
                <td class="mono"><strong>${escapeHtml(entry.duration)}</strong></td>
                <td class="mono">${escapeHtml(entry.pace || "—")}</td>
                <td class="mono">${escapeHtml(entry.verifiedDate || "—")}</td>
            </tr>
        `;
    }).join("");
}

function populateEventFilter(events) {
    if (eventsLoaded || !events?.length) return;
    const currentVal = eventFilter.value;
    eventFilter.innerHTML = `<option value="">All Events</option>` +
        events.map((ev) => `<option value="${escapeHtml(ev.id)}">${escapeHtml(ev.title)}</option>`).join("");
    const paramEventId = new URLSearchParams(window.location.search).get("eventId");
    eventFilter.value = currentVal || paramEventId || "";
    eventsLoaded = true;
}

async function loadLeaderboard() {
    clearAlert(alertBox);
    offlineBanner.classList.add("hidden");
    tableBody.innerHTML = `
        <tr><td colspan="9"><div class="skeleton skeleton-line" style="margin:0.4rem 0;"></div></td></tr>
        <tr><td colspan="9"><div class="skeleton skeleton-line" style="margin:0.4rem 0;"></div></td></tr>
    `;

    try {
        const result = await leaderboardService.getVerifiedLeaderboard({
            eventId: eventFilter.value,
            category: categoryFilter.value
        });

        const hadUrlPreselect = !eventsLoaded && new URLSearchParams(window.location.search).get("eventId");
        populateEventFilter(result.events);
        if (hadUrlPreselect && eventFilter.value) {
            return loadLeaderboard();
        }

        leaderboardSourceBadge.textContent = "Approved Runs Only";
        leaderboardSourceBadge.className = "badge badge-approved";
        const entries = result.entries || [];
        renderPodium(entries, false);
        renderTable(entries, false);
    } catch (error) {
        if (error.status === 0) {
            renderBackendOfflineBanner(offlineBanner, () => {
                eventsLoaded = false;
                loadLeaderboard();
            });
            populateEventFilter(PREVIEW_DATA.events);
            const evId = eventFilter.value;
            const cat = categoryFilter.value;
            const demoEntries = PREVIEW_DATA.leaderboard.filter((e) => {
                return (!evId || String(e.eventId) === String(evId)) && (!cat || e.category === cat);
            });
            leaderboardSourceBadge.textContent = "DEMO DATA";
            leaderboardSourceBadge.className = "badge badge-demo";
            renderPodium(demoEntries, true);
            renderTable(demoEntries, true);
            return;
        }
        showAlert(alertBox, "error", error.message);
        podiumGrid.innerHTML = "";
        tableBody.innerHTML = "";
    }
}

[eventFilter, categoryFilter].forEach((el) => el.addEventListener("change", loadLeaderboard));
resetBtn.addEventListener("click", () => {
    eventFilter.value = "";
    categoryFilter.value = "";
    loadLeaderboard();
});

initSharedLayout();
loadLeaderboard();
