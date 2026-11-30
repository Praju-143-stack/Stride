import { apiRequest } from "../api.js";
import { setStoredUser } from "../config.js";

/**
 * Participant Dashboard & Run Submission REST API client.
 */
export const runService = {
    async getParticipantOverview() {
        const [profileRes, regRes, runsRes] = await Promise.all([
            apiRequest("/api/auth/me"),
            apiRequest("/api/registrations/my"),
            apiRequest("/api/runs/my")
        ]);
        if (profileRes.data) {
            setStoredUser(profileRes.data);
        }
        return {
            participant: profileRes.data,
            registrations: regRes.data,
            runs: runsRes.data
        };
    },

    async submitRun(formData) {
        const result = await apiRequest("/api/runs", {
            method: "POST",
            body: formData
        });
        return result.data;
    }
};
