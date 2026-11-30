import { apiRequest } from "../api.js";

/**
 * Community Impact REST API client (/api/community/*).
 */
export const communityService = {
    async listCategories() {
        const result = await apiRequest("/api/community/categories");
        return result.data;
    },

    async listActivities({ categoryCode = "", status = "", search = "", location = "", fromDate = "", toDate = "", lat = null, lng = null } = {}) {
        const params = new URLSearchParams();
        if (categoryCode) params.set("categoryCode", categoryCode);
        if (status) params.set("status", status);
        if (search) params.set("search", search);
        if (location) params.set("location", location);
        if (fromDate) params.set("fromDate", fromDate);
        if (toDate) params.set("toDate", toDate);
        if (lat !== null && lng !== null) {
            params.set("lat", String(lat));
            params.set("lng", String(lng));
        }
        const query = params.toString();
        const result = await apiRequest(`/api/community/activities${query ? `?${query}` : ""}`);
        return result.data;
    },

    async getActivity(id) {
        const result = await apiRequest(`/api/community/activities/${encodeURIComponent(id)}`);
        return result.data;
    },

    async register(activityId) {
        const result = await apiRequest(`/api/community/activities/${encodeURIComponent(activityId)}/register`, {
            method: "POST"
        });
        return result.data;
    },

    async cancel(activityId) {
        const result = await apiRequest(`/api/community/activities/${encodeURIComponent(activityId)}/cancel`, {
            method: "POST"
        });
        return result.data;
    },

    async getMySummary() {
        const result = await apiRequest("/api/community/registrations/my");
        return result.data;
    }
};
