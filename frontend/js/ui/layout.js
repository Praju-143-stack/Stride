import { clearSession, getAuthToken, getStoredUser } from "../config.js";
import { initScrollReveals } from "./animations.js";

/**
 * Shared navigation, role-aware auth controls, demo fallback banner,
 * and standard validation/status helpers across all pages.
 */
export function initSharedLayout() {
    const navToggle = document.getElementById("navToggle");
    const primaryNav = document.getElementById("primaryNav");

    if (navToggle && primaryNav) {
        navToggle.addEventListener("click", () => {
            const isOpen = primaryNav.classList.toggle("is-open");
            navToggle.setAttribute("aria-expanded", String(isOpen));
        });

        primaryNav.querySelectorAll("a").forEach((link) => {
            link.addEventListener("click", () => {
                primaryNav.classList.remove("is-open");
                navToggle.setAttribute("aria-expanded", "false");
            });
        });
    }

    const currentFile = window.location.pathname.split("/").pop() || "index.html";
    document.querySelectorAll(".primary-nav a").forEach((link) => {
        if (link.getAttribute("href") === currentFile) {
            link.classList.add("is-active");
        }
    });

    syncAuthNavigation();
    initScrollReveals();
}

export function syncAuthNavigation() {
    const token = getAuthToken();
    const user = getStoredUser();
    const isAuthenticated = Boolean(token && user);
    const isAdmin = isAuthenticated && user.role === "ADMIN";

    document.querySelectorAll('.primary-nav a[href="admin.html"], .footer-links a[href="admin.html"]').forEach((link) => {
        link.classList.toggle("hidden", !isAdmin);
    });

    const navActions = document.querySelector(".nav-actions");
    if (!navActions) return;

    if (isAuthenticated) {
        navActions.innerHTML = `
            ${isAdmin ? `<a href="admin.html" class="btn btn-sm btn-outline">Admin Panel</a>` : ""}
            <span class="badge badge-info" title="${escapeHtml(user.email || "")}">
                ${escapeHtml(user.fullName || user.email)} · ${escapeHtml(user.role)}
            </span>
            <button type="button" class="btn btn-sm btn-ghost" id="navLogoutBtn">Log Out</button>
        `;
        document.getElementById("navLogoutBtn")?.addEventListener("click", () => {
            clearSession();
            window.location.href = "login.html";
        });
    } else {
        navActions.innerHTML = `
            <a href="login.html" class="btn btn-sm btn-ghost">Log In</a>
            <a href="register.html" class="btn btn-sm btn-primary">Join Free</a>
        `;
    }
}

export function renderBackendOfflineBanner(container, onRetry) {
    if (!container) return;
    container.innerHTML = `
        <div class="demo-banner">
            <div>
                <span class="badge badge-demo" style="margin-right: 0.5rem;">DEMO DATA</span>
                <strong>Backend connection unavailable (<code>http://localhost:8080</code>).</strong>
                Showing clearly labeled sample preview records so you can explore the interface.
            </div>
            <button type="button" class="btn btn-sm btn-outline" id="retryBackendBtn">Retry Live API</button>
        </div>
    `;
    container.classList.remove("hidden");
    document.getElementById("retryBackendBtn")?.addEventListener("click", () => {
        if (typeof onRetry === "function") onRetry();
    });
}

export function getEventCoverImage(eventItem) {
    const title = String(eventItem?.title || "").toLowerCase();
    if (title.includes("night") || title.includes("city") || title.includes("midnight")) {
        return "assets/images/event-night.jpg";
    }
    if (title.includes("trail") || title.includes("mountain") || title.includes("park")) {
        return "assets/images/event-trail.jpg";
    }
    return "assets/images/event-coastal.jpg";
}

export function buildLoginRedirectUrl() {
    const current = window.location.pathname.split("/").pop() || "dashboard.html";
    const query = window.location.search || "";
    return `login.html?next=${encodeURIComponent(current + query)}`;
}

export function renderUnauthorizedPanel(container, message = "Sign in to view this page.") {
    if (!container) return;
    container.innerHTML = `
        <div class="card" style="text-align: center; padding: 2.5rem 1.5rem;">
            <span class="badge badge-pending">Authentication Required (401)</span>
            <h2 style="margin: 0.8rem 0 0.45rem;">Sign In Required</h2>
            <p class="section-sub" style="margin: 0 auto 1.35rem; max-width: 48ch;">${escapeHtml(message)}</p>
            <div style="display: flex; justify-content: center; gap: 0.75rem; flex-wrap: wrap;">
                <a href="${buildLoginRedirectUrl()}" class="btn btn-primary">Go to Login</a>
                <a href="register.html" class="btn btn-outline">Create Account</a>
            </div>
        </div>
    `;
}

export function renderForbiddenPanel(container, message = "Administrator privileges are required to access this page.") {
    if (!container) return;
    container.innerHTML = `
        <div class="card" style="text-align: center; padding: 2.5rem 1.5rem;">
            <span class="badge badge-rejected">Access Denied (403)</span>
            <h2 style="margin: 0.8rem 0 0.45rem;">Administrator Access Only</h2>
            <p class="section-sub" style="margin: 0 auto 1.35rem; max-width: 48ch;">${escapeHtml(message)}</p>
            <div style="display: flex; justify-content: center; gap: 0.75rem; flex-wrap: wrap;">
                <a href="dashboard.html" class="btn btn-primary">Return to Participant Dashboard</a>
                <a href="events.html" class="btn btn-outline">Browse Events</a>
            </div>
        </div>
    `;
}

export function showAlert(container, type, message) {
    if (!container) return;
    container.className = `alert alert-${type}`;
    container.textContent = message;
    container.classList.remove("hidden");
}

export function clearAlert(container) {
    if (!container) return;
    container.classList.add("hidden");
    container.textContent = "";
}

export function setFieldError(inputId, message) {
    const input = document.getElementById(inputId);
    const errorEl = document.getElementById(`${inputId}Error`);
    if (input) {
        input.classList.toggle("is-invalid", Boolean(message));
    }
    if (errorEl) {
        errorEl.textContent = message || "";
    }
}

export function applyBackendValidationErrors(validationErrors, fieldIdMap) {
    if (!validationErrors || typeof validationErrors !== "object") return;
    for (const [field, msg] of Object.entries(validationErrors)) {
        const inputId = fieldIdMap[field];
        if (inputId) setFieldError(inputId, msg);
    }
}

export function setButtonLoading(button, isLoading, loadingText, defaultText) {
    if (!button) return;
    button.disabled = isLoading;
    button.textContent = isLoading ? loadingText : defaultText;
}

export function statusBadgeClass(status) {
    const normalized = String(status || "").toUpperCase();
    if (normalized === "APPROVED" || normalized === "OPEN") return "badge-approved";
    if (normalized === "PENDING" || normalized === "UPCOMING") return "badge-pending";
    if (normalized === "REJECTED" || normalized === "CLOSED") return "badge-rejected";
    return "badge-info";
}

export function getInitials(fullName) {
    const parts = String(fullName || "R").trim().split(/\s+/);
    return parts.slice(0, 2).map((p) => p[0]?.toUpperCase() || "").join("") || "R";
}

export function openModal(target) {
    const modalElement = typeof target === "string" ? document.getElementById(target) : target;
    if (!modalElement) return;
    modalElement.classList.remove("is-closing", "hidden");
}

export function closeModal(target) {
    const modalElement = typeof target === "string" ? document.getElementById(target) : target;
    if (!modalElement || modalElement.classList.contains("hidden")) return;
    const reduced = window.matchMedia?.("(prefers-reduced-motion: reduce)")?.matches ?? false;
    if (reduced) {
        modalElement.classList.add("hidden");
        return;
    }
    modalElement.classList.add("is-closing");
    window.setTimeout(() => {
        modalElement.classList.add("hidden");
        modalElement.classList.remove("is-closing");
    }, 190);
}

export function setStatusBox(container, message, type = "info") {
    if (!container) return;
    if (!message) {
        container.classList.add("hidden");
        container.textContent = "";
        return;
    }
    container.className = `alert alert-${type}`;
    container.textContent = message;
    container.classList.remove("hidden");
}

export function formatDate(value) {
    if (!value) return "—";
    const d = new Date(value);
    if (Number.isNaN(d.getTime())) return String(value);
    return d.toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

export function formatDateTime(value) {
    if (!value) return "—";
    const d = new Date(value);
    if (Number.isNaN(d.getTime())) return String(value);
    return d.toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
}

export function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#39;");
}

export function getLocalIsoDate(date = new Date()) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}
