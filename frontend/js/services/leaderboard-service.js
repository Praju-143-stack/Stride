import { apiRequest } from "../api.js";

/**
 * Verified Leaderboard REST API client (/api/leaderboard).
 */
export const leaderboardService = {
    async getVerifiedLeaderboard({ eventId = "", category = "" } = {}) {
        const params = new URLSearchParams();
        if (eventId) params.set("eventId", eventId);
        if (category) params.set("category", category);

        const [eventsRes, boardRes] = await Promise.all([
            apiRequest("/api/events"),
            apiRequest(`/api/leaderboard${params.toString() ? `?${params}` : ""}`)
        ]);

        return {
            events: eventsRes.data || [],
            entries: boardRes.data || []
        };
    }
};
