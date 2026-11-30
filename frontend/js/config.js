const API_BASE_STORAGE_KEY = "stridepulse_api_base_url";
const TOKEN_STORAGE_KEY = "stridepulse_jwt_token";
const USER_STORAGE_KEY = "stridepulse_current_user";

/**
 * Resolves the Spring Boot backend base URL.
 */
export function getDefaultApiBaseUrl() {
    // If window.STRIDEPULSE_BACKEND_URL is configured (e.g., in production), use it
    if (window.STRIDEPULSE_BACKEND_URL && window.STRIDEPULSE_BACKEND_URL.trim()) {
        return window.STRIDEPULSE_BACKEND_URL.trim().replace(/\/+$/, "");
    }

    const { protocol, hostname, port, origin } = window.location;
    // When running hosted on Vercel with rewrites or on the same domain/port
    if (protocol.startsWith("http") && (port === "8080" || port === "" || hostname.endsWith(".vercel.app"))) {
        return origin;
    }
    if (protocol.startsWith("http") && hostname) {
        return `${protocol}//${hostname}:8080`;
    }
    return "http://localhost:8080";
}

export function getApiBaseUrl() {
    const saved = window.localStorage.getItem(API_BASE_STORAGE_KEY);
    return saved && saved.trim() ? saved.trim().replace(/\/+$/, "") : getDefaultApiBaseUrl();
}

export function setApiBaseUrl(url) {
    const normalized = url.trim().replace(/\/+$/, "");
    window.localStorage.setItem(API_BASE_STORAGE_KEY, normalized);
    return normalized;
}

export function resetApiBaseUrl() {
    window.localStorage.removeItem(API_BASE_STORAGE_KEY);
    return getDefaultApiBaseUrl();
}

export function getAuthToken() {
    return window.localStorage.getItem(TOKEN_STORAGE_KEY) || "";
}

export function setAuthToken(token) {
    if (token) {
        window.localStorage.setItem(TOKEN_STORAGE_KEY, token);
    } else {
        window.localStorage.removeItem(TOKEN_STORAGE_KEY);
    }
}

export function getStoredUser() {
    try {
        const raw = window.localStorage.getItem(USER_STORAGE_KEY);
        return raw ? JSON.parse(raw) : null;
    } catch {
        return null;
    }
}

export function setStoredUser(user) {
    if (user) {
        window.localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
    } else {
        window.localStorage.removeItem(USER_STORAGE_KEY);
    }
}

export function clearSession() {
    window.localStorage.removeItem(TOKEN_STORAGE_KEY);
    window.localStorage.removeItem(USER_STORAGE_KEY);
}

export function resolveBackendAssetUrl(url) {
    if (!url) return "";
    if (url.startsWith("data:") || url.startsWith("http://") || url.startsWith("https://")) {
        return url;
    }
    if (url.startsWith("/")) {
        return `${getApiBaseUrl()}${url}`;
    }
    return url;
}
