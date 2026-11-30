import { apiRequest } from "../api.js";

/**
 * Administrator REST API client (/api/admin/*).
 */
export const adminService = {
    async getStats() {
        const result = await apiRequest("/api/admin/stats");
        return result.data;
    },

    async listSubmissions(status = "") {
        const query = status ? `?status=${encodeURIComponent(status)}` : "";
        const result = await apiRequest(`/api/admin/submissions${query}`);
        return result.data;
    },

    async reviewSubmission(submissionId, { decision, note }) {
        const result = await apiRequest(`/api/admin/submissions/${encodeURIComponent(submissionId)}`, {
            method: "PATCH",
            body: { decision, note }
        });
        return result.data;
    },

    async createEvent(eventPayload) {
        const result = await apiRequest("/api/admin/events", {
            method: "POST",
            body: eventPayload
        });
        return result.data;
    },

    async updateEvent(eventId, eventPayload) {
        const result = await apiRequest(`/api/admin/events/${encodeURIComponent(eventId)}`, {
            method: "PUT",
            body: eventPayload
        });
        return result.data;
    },

    async updateEventStatus(eventId, status) {
        const result = await apiRequest(`/api/admin/events/${encodeURIComponent(eventId)}/status`, {
            method: "PATCH",
            body: { status }
        });
        return result.data;
    },

    async deleteEvent(eventId) {
        await apiRequest(`/api/admin/events/${encodeURIComponent(eventId)}`, {
            method: "DELETE"
        });
    },

    async listRegistrations(eventId = "") {
        const query = eventId ? `?eventId=${encodeURIComponent(eventId)}` : "";
        const result = await apiRequest(`/api/admin/registrations${query}`);
        return result.data;
    },

    async listParticipants() {
        const result = await apiRequest("/api/admin/participants");
        return result.data;
    },

    async listCertificates() {
        const result = await apiRequest("/api/admin/certificates");
        return result.data;
    },

    async createCommunityActivity(payload) {
        const result = await apiRequest("/api/admin/community/activities", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async updateCommunityActivity(id, payload) {
        const result = await apiRequest(`/api/admin/community/activities/${encodeURIComponent(id)}`, {
            method: "PUT",
            body: payload
        });
        return result.data;
    },

    async uploadCommunityImage(id, file) {
        const formData = new FormData();
        formData.append("image", file);
        const result = await apiRequest(`/api/admin/community/activities/${encodeURIComponent(id)}/image`, {
            method: "POST",
            body: formData
        });
        return result.data;
    },

    async updateCommunityStatus(id, status) {
        const result = await apiRequest(`/api/admin/community/activities/${encodeURIComponent(id)}/status`, {
            method: "PATCH",
            body: { status }
        });
        return result.data;
    },

    async deleteCommunityActivity(id) {
        await apiRequest(`/api/admin/community/activities/${encodeURIComponent(id)}`, {
            method: "DELETE"
        });
    },

    async listCommunityVolunteers(activityId) {
        const result = await apiRequest(`/api/admin/community/activities/${encodeURIComponent(activityId)}/volunteers`);
        return result.data;
    },

    async recordCommunityImpact(activityId, payload) {
        const result = await apiRequest(`/api/admin/community/activities/${encodeURIComponent(activityId)}/impact`, {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async verifyVolunteer(registrationId, payload) {
        const result = await apiRequest(`/api/admin/community/registrations/${encodeURIComponent(registrationId)}/verify`, {
            method: "PATCH",
            body: payload
        });
        return result.data;
    },

    // ---- RunSafe Extensions ----

    async listAdminGpsRuns() {
        const result = await apiRequest("/api/admin/gps-runs");
        return result.data;
    },

    async updateSafetyConfig(payload) {
        const result = await apiRequest("/api/admin/safety/config", {
            method: "PUT",
            body: payload
        });
        return result.data;
    },

    async listSafetyIncidents() {
        const result = await apiRequest("/api/admin/safety/incidents");
        return result.data;
    },

    async setUserRestricted(userId, restricted) {
        const result = await apiRequest(`/api/admin/users/${encodeURIComponent(userId)}/restrict`, {
            method: "PATCH",
            body: { restricted }
        });
        return result.data;
    },

    async listBuddyReports() {
        const result = await apiRequest("/api/admin/buddy/reports");
        return result.data;
    },

    async reviewBuddyReport(reportId, payload) {
        const result = await apiRequest(`/api/admin/buddy/reports/${encodeURIComponent(reportId)}/review`, {
            method: "PATCH",
            body: payload
        });
        return result.data;
    },

    async listAdminGroupRuns() {
        const result = await apiRequest("/api/admin/buddy/groups");
        return result.data;
    },

    async cancelAdminGroupRun(groupId) {
        const result = await apiRequest(`/api/admin/buddy/groups/${encodeURIComponent(groupId)}/cancel`, {
            method: "PATCH"
        });
        return result.data;
    },

    async listAdminBuddyProfiles() {
        const result = await apiRequest("/api/admin/buddy/profiles");
        return result.data;
    }
};
