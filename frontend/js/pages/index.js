import { apiRequest } from "../api.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { eventService } from "../services/event-service.js";
import { leaderboardService } from "../services/leaderboard-service.js";
import { animateCounter, initHeroParallax, initProgressBars, initScrollReveals } from "../ui/animations.js";
import {
    escapeHtml,
    getEventCoverImage,
    initSharedLayout,
    renderBackendOfflineBanner,
    setButtonLoading,
    statusBadgeClass
} from "../ui/layout.js";

const featuredGrid = document.getElementById("featuredEventsGrid");
const offlineBannerHost = document.getElementById("landingOfflineBanner");
const heroBgMedia = document.getElementById("heroBgMedia");
const heroRunnersCount = document.getElementById("heroRunnersCount");
const heroTotalDistance = document.getElementById("heroTotalDistance");
const heroActiveEvents = document.getElementById("heroActiveEvents");
const heroStatsBadge = document.getElementById("heroStatsBadge");
const achieveFinishes = document.getElementById("achieveFinishes");
const landingHealthText = document.getElementById("landingHealthText");
const checkBackendBtn = document.getElementById("checkBackendBtn");

function renderEventCards(events, isDemo) {
    const featured = events.slice(0, 3);
    if (!featured.length) {
        featuredGrid.innerHTML = `
            <div class="card" style="grid-column: 1 / -1; text-align: center;">
                <h3>No Events Published Yet</h3>
                <p class="section-sub">An administrator can publish the first virtual running event from the Admin Console.</p>
            </div>
        `;
        return;
    }

    featuredGrid.innerHTML = featured.map((ev, idx) => `
        <article class="event-card" data-reveal data-reveal-delay="${idx * 90}">
            <div class="event-media">
                <img src="${escapeHtml(ev.image || getEventCoverImage(ev))}" alt="${escapeHtml(ev.title)}" loading="lazy">
                <div class="event-media-overlay">
                    <div class="event-media-top">
                        <span class="badge ${statusBadgeClass(ev.status)}">${escapeHtml(ev.status)}</span>
                        ${isDemo ? `<span class="badge badge-demo">DEMO DATA</span>` : `<span class="badge badge-info">${ev.participantsCount ?? 0} runners</span>`}
                    </div>
                    <h3>${escapeHtml(ev.title)}</h3>
                </div>
            </div>
            <div class="event-body">
                <p class="event-desc">${escapeHtml(ev.description)}</p>
                <div class="event-meta">
                    <div><strong>Deadline:</strong><br>${escapeHtml(ev.endDate)}</div>
                    <div><strong>Entrants:</strong><br>${ev.participantsCount ?? 0} participants</div>
                </div>
                <div class="distance-pills">
                    ${(ev.distances || []).map((d) => `<span class="distance-chip">${escapeHtml(d)}</span>`).join("")}
                </div>
                <div class="event-footer">
                    <a href="events.html?eventId=${encodeURIComponent(ev.id)}" class="btn btn-primary btn-sm" style="flex:1;">
                        View &amp; Register
                    </a>
                </div>
            </div>
        </article>
    `).join("");
}

async function loadLandingOverview() {
    offlineBannerHost.classList.add("hidden");
    try {
        const [events, board] = await Promise.all([
            eventService.listEvents(),
            leaderboardService.getVerifiedLeaderboard()
        ]);

        const items = events || [];
        const entries = board?.entries || [];
        const openCount = items.filter((e) => e.status === "OPEN").length;
        const totalEntrants = items.reduce((sum, e) => sum + (e.participantsCount || 0), 0);
        const totalVerifiedKm = entries.reduce((sum, e) => sum + Number(e.distanceKm || 0), 0);

        heroStatsBadge.textContent = "Live MySQL";
        heroStatsBadge.className = "floating-pill blue";
        animateCounter(heroRunnersCount, totalEntrants);
        animateCounter(heroTotalDistance, totalVerifiedKm, { decimals: 1, suffix: " km" });
        animateCounter(heroActiveEvents, openCount);
        animateCounter(achieveFinishes, entries.length);

        renderEventCards(items, false);
    } catch (error) {
        if (error.status === 0) {
            renderBackendOfflineBanner(offlineBannerHost, () => {
                checkBackendHealth();
                loadLandingOverview();
            });
            heroStatsBadge.textContent = "DEMO DATA";
            heroStatsBadge.className = "floating-pill orange";
            animateCounter(heroRunnersCount, PREVIEW_DATA.landingTotals.registeredRunners);
            animateCounter(heroTotalDistance, PREVIEW_DATA.landingTotals.totalDistanceKm, { suffix: " km" });
            animateCounter(heroActiveEvents, PREVIEW_DATA.events.filter((e) => e.status === "OPEN").length);
            animateCounter(achieveFinishes, PREVIEW_DATA.leaderboard.length);
            renderEventCards(PREVIEW_DATA.events, true);
        } else {
            featuredGrid.innerHTML = `<div class="alert alert-error" style="grid-column: 1 / -1;">${escapeHtml(error.message)}</div>`;
        }
    }
    initScrollReveals();
}

async function checkBackendHealth() {
    landingHealthText.textContent = "Checking...";
    setButtonLoading(checkBackendBtn, true, "Checking...", "Check API");
    try {
        const res = await apiRequest("/api/health");
        if (res.data?.status === "UP") {
            landingHealthText.textContent = `UP · MySQL (${res.data.database?.responseTimeMs ?? "?"} ms)`;
        } else {
            landingHealthText.textContent = `DEGRADED (${res.data?.status ?? "ERROR"})`;
        }
    } catch {
        landingHealthText.textContent = "Offline (:8080)";
    } finally {
        setButtonLoading(checkBackendBtn, false, "Checking...", "Check API");
    }
}

initSharedLayout();
initHeroParallax(heroBgMedia);
initProgressBars();
checkBackendBtn?.addEventListener("click", checkBackendHealth);
checkBackendHealth();
loadLandingOverview();
