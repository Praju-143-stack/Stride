import { apiRequest } from "../api.js";

/**
 * Events & Registrations REST API client (/api/events, /api/registrations).
 */
export const eventService = {
    async listEvents() {
        const result = await apiRequest("/api/events");
        return result.data;
    },

    async getEvent(eventId) {
        const result = await apiRequest(`/api/events/${encodeURIComponent(eventId)}`);
        return result.data;
    },

    async registerForEvent({ eventId, selectedDistance }) {
        const result = await apiRequest("/api/registrations", {
            method: "POST",
            body: { eventId, selectedDistance }
        });
        return result.data;
    }
};
