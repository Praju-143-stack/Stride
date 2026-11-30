import { clearSession, getApiBaseUrl, getAuthToken } from "./config.js";

/**
 * Structured HTTP/API error preserving status code and field-level validation errors.
 */
export class ApiError extends Error {
    constructor(message, status = 0, validationErrors = null) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.validationErrors = validationErrors;
    }
}

/**
 * Shared Fetch API client for Spring Boot REST endpoints.
 * Injects JWT Bearer tokens, handles multipart FormData, and normalizes 4xx/5xx responses.
 */
export async function apiRequest(path, options = {}) {
    const baseUrl = getApiBaseUrl();
    const url = `${baseUrl}${path.startsWith("/") ? path : `/${path}`}`;
    const controller = new AbortController();
    const timeoutId = window.setTimeout(() => controller.abort(), options.timeoutMs ?? 12000);

    const isFormData = options.body instanceof FormData;
    const token = getAuthToken();

    const headers = {
        Accept: "application/json",
        ...(!isFormData && options.body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(options.headers ?? {})
    };

    try {
        const response = await fetch(url, {
            method: options.method ?? "GET",
            headers,
            body: options.body
                ? isFormData
                    ? options.body
                    : JSON.stringify(options.body)
                : undefined,
            signal: controller.signal
        });

        const contentType = response.headers.get("content-type") ?? "";
        const payload = contentType.includes("application/json")
            ? await response.json()
            : { raw: await response.text() };

        if (response.status === 401 && token && !options.skipAuthReset) {
            clearSession();
        }

        if (!response.ok) {
            const msg = payload?.message
                || (response.status === 401 ? "Please sign in to continue." : null)
                || (response.status === 403 ? "You do not have permission to perform this action." : null)
                || `Request failed (HTTP ${response.status}).`;
            throw new ApiError(msg, response.status, payload?.validationErrors || null);
        }

        return {
            ok: true,
            status: response.status,
            url,
            data: payload
        };
    } catch (error) {
        if (error instanceof ApiError) {
            throw error;
        }
        if (error.name === "AbortError") {
            throw new ApiError(`Request timed out contacting ${url}`, 0);
        }
        throw new ApiError(`Unable to reach Spring Boot backend at ${url}. Ensure the server is running.`, 0);
    } finally {
        window.clearTimeout(timeoutId);
    }
}
