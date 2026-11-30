import { apiRequest } from "../api.js";
import { clearSession, setAuthToken, setStoredUser } from "../config.js";

/**
 * Authentication REST API client (/api/auth/*).
 */
export const authService = {
    async register(registrationPayload) {
        const result = await apiRequest("/api/auth/register", {
            method: "POST",
            body: registrationPayload,
            skipAuthReset: true
        });
        if (result.data?.token) {
            setAuthToken(result.data.token);
            setStoredUser(result.data.user || null);
        }
        return result.data;
    },

    async login(credentials) {
        const result = await apiRequest("/api/auth/login", {
            method: "POST",
            body: credentials,
            skipAuthReset: true
        });
        if (result.data?.token) {
            setAuthToken(result.data.token);
            setStoredUser(result.data.user || null);
        }
        return result.data;
    },

    async getCurrentUser() {
        const result = await apiRequest("/api/auth/me");
        if (result.data) {
            setStoredUser(result.data);
        }
        return result.data;
    },

    logout() {
        clearSession();
    }
};
