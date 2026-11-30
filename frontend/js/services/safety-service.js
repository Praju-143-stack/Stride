import { apiRequest } from "../api.js";

/**
 * Emergency & Medical Support REST API client (/api/safety/*).
 */
export const safetyService = {
    async getConfig() {
        const result = await apiRequest("/api/safety/config");
        return result.data;
    },

    async listContacts() {
        const result = await apiRequest("/api/safety/contacts");
        return result.data;
    },

    async addContact(payload) {
        const result = await apiRequest("/api/safety/contacts", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async updateContact(id, payload) {
        const result = await apiRequest(`/api/safety/contacts/${encodeURIComponent(id)}`, {
            method: "PUT",
            body: payload
        });
        return result.data;
    },

    async deleteContact(id) {
        const result = await apiRequest(`/api/safety/contacts/${encodeURIComponent(id)}`, {
            method: "DELETE"
        });
        return result.data;
    },

    async triggerEmergency(payload) {
        const result = await apiRequest("/api/safety/emergency", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async stopSharing(incidentId) {
        const result = await apiRequest(`/api/safety/emergency/${encodeURIComponent(incidentId)}/stop-sharing`, {
            method: "POST"
        });
        return result.data;
    },

    async resolveIncident(incidentId) {
        const result = await apiRequest(`/api/safety/emergency/${encodeURIComponent(incidentId)}/resolve`, {
            method: "POST"
        });
        return result.data;
    },

    async listMyIncidents() {
        const result = await apiRequest("/api/safety/emergency/my");
        return result.data;
    }
};
