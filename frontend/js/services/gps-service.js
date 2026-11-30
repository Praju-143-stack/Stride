import { apiRequest } from "../api.js";

/**
 * GPS Run Tracking REST API client (/api/gps-runs/*).
 */
export const gpsService = {
    async startRun({ eventId = null, category = "" } = {}) {
        const result = await apiRequest("/api/gps-runs/start", {
            method: "POST",
            body: { eventId, category }
        });
        return result.data;
    },

    async trackRun(runId, { points, elapsedSeconds, estimatedSteps, stepSource }) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}/track`, {
            method: "PUT",
            body: { points, elapsedSeconds, estimatedSteps, stepSource }
        });
        return result.data;
    },

    async updateStatus(runId, { status, elapsedSeconds, estimatedSteps, stepSource }) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}/status`, {
            method: "PATCH",
            body: { status, elapsedSeconds, estimatedSteps, stepSource }
        });
        return result.data;
    },

    async finishRun(runId, payload) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}/finish`, {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async listMyRuns() {
        const result = await apiRequest("/api/gps-runs/my");
        return result.data;
    },

    async getRunDetails(runId) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}`);
        return result.data;
    },

    async discardRun(runId) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}/discard`, {
            method: "POST"
        });
        return result.data;
    },

    async updateEmergencyStatus(runId, emergencyStatus) {
        const result = await apiRequest(`/api/gps-runs/${encodeURIComponent(runId)}/emergency-status`, {
            method: "PATCH",
            body: { emergencyStatus }
        });
        return result.data;
    }
};
