import { apiRequest } from "../api.js";

/**
 * Run With Me Buddy REST API client (/api/buddy/*).
 */
export const buddyService = {
    async getMyProfile() {
        const result = await apiRequest("/api/buddy/profile/me");
        return result.data;
    },

    async upsertMyProfile(payload) {
        const result = await apiRequest("/api/buddy/profile/me", {
            method: "PUT",
            body: payload
        });
        return result.data;
    },

    async discover(filters = {}) {
        const params = new URLSearchParams();
        Object.entries(filters).forEach(([key, val]) => {
            if (val !== undefined && val !== null && String(val).trim() !== "") {
                params.set(key, String(val).trim());
            }
        });
        const qs = params.toString();
        const result = await apiRequest(`/api/buddy/discover${qs ? "?" + qs : ""}`);
        return result.data;
    },

    async sendRequest(receiverUserId, message = "") {
        const result = await apiRequest("/api/buddy/requests", {
            method: "POST",
            body: { receiverUserId, message }
        });
        return result.data;
    },

    async listIncomingRequests() {
        const result = await apiRequest("/api/buddy/requests/incoming");
        return result.data;
    },

    async listOutgoingRequests() {
        const result = await apiRequest("/api/buddy/requests/outgoing");
        return result.data;
    },

    async acceptRequest(requestId) {
        const result = await apiRequest(`/api/buddy/requests/${encodeURIComponent(requestId)}/accept`, {
            method: "POST"
        });
        return result.data;
    },

    async rejectRequest(requestId) {
        const result = await apiRequest(`/api/buddy/requests/${encodeURIComponent(requestId)}/reject`, {
            method: "POST"
        });
        return result.data;
    },

    async cancelRequest(requestId) {
        const result = await apiRequest(`/api/buddy/requests/${encodeURIComponent(requestId)}/cancel`, {
            method: "POST"
        });
        return result.data;
    },

    async listConnections() {
        const result = await apiRequest("/api/buddy/connections");
        return result.data;
    },

    async removeConnection(peerUserId) {
        const result = await apiRequest(`/api/buddy/connections/${encodeURIComponent(peerUserId)}`, {
            method: "DELETE"
        });
        return result.data;
    },

    async blockUser(targetUserId) {
        const result = await apiRequest(`/api/buddy/block/${encodeURIComponent(targetUserId)}`, {
            method: "POST"
        });
        return result.data;
    },

    async unblockUser(targetUserId) {
        const result = await apiRequest(`/api/buddy/block/${encodeURIComponent(targetUserId)}`, {
            method: "DELETE"
        });
        return result.data;
    },

    async listBlocks() {
        const result = await apiRequest("/api/buddy/blocks");
        return result.data;
    },

    async reportUser(payload) {
        const result = await apiRequest("/api/buddy/reports", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async sendInvitation(payload) {
        const result = await apiRequest("/api/buddy/invitations", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async listInvitations() {
        const result = await apiRequest("/api/buddy/invitations");
        return result.data;
    },

    async acceptInvitation(id) {
        const result = await apiRequest(`/api/buddy/invitations/${encodeURIComponent(id)}/accept`, { method: "POST" });
        return result.data;
    },

    async declineInvitation(id) {
        const result = await apiRequest(`/api/buddy/invitations/${encodeURIComponent(id)}/decline`, { method: "POST" });
        return result.data;
    },

    async cancelInvitation(id) {
        const result = await apiRequest(`/api/buddy/invitations/${encodeURIComponent(id)}/cancel`, { method: "POST" });
        return result.data;
    },

    async createGroup(payload) {
        const result = await apiRequest("/api/buddy/groups", {
            method: "POST",
            body: payload
        });
        return result.data;
    },

    async listGroups() {
        const result = await apiRequest("/api/buddy/groups");
        return result.data;
    },

    async joinGroup(id) {
        const result = await apiRequest(`/api/buddy/groups/${encodeURIComponent(id)}/join`, { method: "POST" });
        return result.data;
    },

    async leaveGroup(id) {
        const result = await apiRequest(`/api/buddy/groups/${encodeURIComponent(id)}/leave`, { method: "POST" });
        return result.data;
    },

    async updateGroupStatus(id, status) {
        const result = await apiRequest(`/api/buddy/groups/${encodeURIComponent(id)}/status`, {
            method: "PATCH",
            body: { status }
        });
        return result.data;
    },

    async updateGroupLiveLocation(id, payload) {
        const result = await apiRequest(`/api/buddy/groups/${encodeURIComponent(id)}/location`, {
            method: "PUT",
            body: payload
        });
        return result.data;
    }
};
