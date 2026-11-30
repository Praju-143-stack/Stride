import { apiRequest } from "../api.js";
import { getApiBaseUrl, getAuthToken } from "../config.js";

/**
 * Digital Completion Certificates REST API client (/api/certificates/*).
 */
export const certificateService = {
    async listMyCertificates() {
        const result = await apiRequest("/api/certificates/my");
        return result.data;
    },

    async getCertificateByNumber(certificateNumber) {
        const result = await apiRequest(`/api/certificates/${encodeURIComponent(certificateNumber.trim())}`);
        return result.data;
    },

    async verifyCertificate(certificateNumber) {
        const result = await apiRequest(`/api/certificates/verify/${encodeURIComponent(certificateNumber.trim())}`);
        return result.data;
    },

    async downloadCertificatePdf(certificateNumber) {
        const token = getAuthToken();
        if (!token) {
            throw new Error("Please sign in to download your PDF certificate.");
        }
        const cleanCode = encodeURIComponent(certificateNumber.trim());
        const url = `${getApiBaseUrl()}/api/certificates/${cleanCode}/pdf`;
        const response = await fetch(url, {
            method: "GET",
            headers: {
                Authorization: `Bearer ${token}`,
                Accept: "application/pdf"
            }
        });

        if (!response.ok) {
            let message = `Unable to download PDF certificate (HTTP ${response.status}).`;
            try {
                const payload = await response.json();
                if (payload?.message) message = payload.message;
            } catch {
                // Ignore non-JSON error body
            }
            throw new Error(message);
        }

        const blob = await response.blob();
        const objectUrl = window.URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = objectUrl;
        link.download = `certificate-${certificateNumber.trim()}.pdf`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        window.URL.revokeObjectURL(objectUrl);
    }
};
