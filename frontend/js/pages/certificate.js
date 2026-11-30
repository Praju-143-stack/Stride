import { getAuthToken, getStoredUser } from "../config.js";
import { PREVIEW_DATA } from "../data/preview-data.js";
import { certificateService } from "../services/certificate-service.js";
import {
    clearAlert,
    escapeHtml,
    initSharedLayout,
    renderBackendOfflineBanner,
    setButtonLoading,
    setFieldError,
    showAlert
} from "../ui/layout.js";

const certOfflineBanner = document.getElementById("certOfflineBanner");
const certAlert = document.getElementById("certAlert");
const certGalleryBadge = document.getElementById("certGalleryBadge");
const myCertificatesList = document.getElementById("myCertificatesList");
const lookupForm = document.getElementById("certLookupForm");
const certCodeInput = document.getElementById("certCodeInput");
const lookupBtn = document.getElementById("certLookupBtn");

const activeSection = document.getElementById("activeCertificateSection");
const certVerifiedBadge = document.getElementById("certVerifiedBadge");
const certRunnerName = document.getElementById("certRunnerName");
const certEventName = document.getElementById("certEventName");
const certDistance = document.getElementById("certDistance");
const certDuration = document.getElementById("certDuration");
const certDate = document.getElementById("certDate");
const certNumber = document.getElementById("certNumber");
const certIssueDate = document.getElementById("certIssueDate");
const printActiveCertBtn = document.getElementById("printActiveCertBtn");
const downloadActivePdfBtn = document.getElementById("downloadActivePdfBtn");

let currentCertificateNumber = null;
let currentCertificateOwnedByUser = false;
let myCertificateNumbers = new Set();
let isOfflineDemo = false;

function renderCertificateSheet(cert, canDownloadPdf, isDemo = false) {
    currentCertificateNumber = cert.certificateNumber;
    currentCertificateOwnedByUser = canDownloadPdf && !isDemo;

    certRunnerName.textContent = cert.participantName;
    certEventName.textContent = `${cert.eventTitle} (${cert.category})`;
    certDistance.textContent = `${Number(cert.distanceKm).toFixed(2)} km`;
    certDuration.textContent = cert.officialDuration;
    certDate.textContent = cert.completionDate || cert.runDate;
    certNumber.textContent = cert.certificateNumber;
    certIssueDate.textContent = cert.issueDate;

    certVerifiedBadge.textContent = isDemo ? "DEMO DATA" : "VERIFIED";
    certVerifiedBadge.className = `badge ${isDemo ? "badge-demo" : "badge-approved"}`;
    downloadActivePdfBtn.classList.toggle("hidden", !currentCertificateOwnedByUser);

    activeSection.classList.remove("hidden");
    activeSection.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

async function verifyCertificatePublicly(code) {
    clearAlert(certAlert);
    setButtonLoading(lookupBtn, true, "Verifying...", "Verify Certificate");
    try {
        const verified = await certificateService.verifyCertificate(code);
        showAlert(certAlert, "success", `Certificate ${verified.certificateNumber} is authentic and verified.`);
        const user = getStoredUser();
        const canDownload = Boolean(
            getAuthToken() && (myCertificateNumbers.has(verified.certificateNumber) || user?.role === "ADMIN")
        );
        renderCertificateSheet(verified, canDownload, false);
    } catch (error) {
        if (error.status === 0) {
            const demoMatch = PREVIEW_DATA.certificates.find(
                (c) => c.certificateNumber.toUpperCase() === code.trim().toUpperCase()
            );
            if (demoMatch) {
                showAlert(certAlert, "warn", `Backend offline — showing DEMO DATA match for ${demoMatch.certificateNumber}.`);
                renderCertificateSheet(demoMatch, false, true);
            } else {
                showAlert(certAlert, "error", "Spring Boot backend (:8080) is offline. Try sample ID SP-2026-09001 or start the backend.");
            }
            return;
        }
        activeSection.classList.add("hidden");
        showAlert(certAlert, "error", error.message);
    } finally {
        setButtonLoading(lookupBtn, false, "Verifying...", "Verify Certificate");
    }
}

function renderGalleryCards(certs, isDemo) {
    if (!certs.length) {
        myCertificatesList.innerHTML = `
            <p class="section-sub">
                No certificates issued yet. Certificates are generated automatically when an administrator approves your run.
            </p>
        `;
        return;
    }

    myCertificatesList.innerHTML = certs.map((c) => `
        <div class="enrolled-item">
            <div>
                <div style="display:flex; align-items:center; gap:0.5rem; flex-wrap:wrap;">
                    <strong>${escapeHtml(c.eventTitle)} (${escapeHtml(c.category)})</strong>
                    <span class="badge ${isDemo ? "badge-demo" : "badge-approved"}">${isDemo ? "DEMO DATA" : "VERIFIED"}</span>
                </div>
                <div class="section-sub" style="font-size: 0.82rem; margin-top: 0.2rem;">
                    ID: <code class="mono">${escapeHtml(c.certificateNumber)}</code> ·
                    ${Number(c.distanceKm).toFixed(2)} km in ${escapeHtml(c.officialDuration)}
                </div>
            </div>
            <div style="display:flex; gap:0.45rem; flex-wrap:wrap;">
                <button type="button" class="btn btn-sm btn-outline" data-preview-cert="${escapeHtml(c.certificateNumber)}">
                    Preview
                </button>
                ${
                    isDemo
                        ? ""
                        : `<button type="button" class="btn btn-sm btn-primary" data-download-pdf="${escapeHtml(c.certificateNumber)}">Download PDF</button>`
                }
            </div>
        </div>
    `).join("");

    myCertificatesList.querySelectorAll("[data-preview-cert]").forEach((btn) => {
        btn.addEventListener("click", () => {
            const found = certs.find((item) => item.certificateNumber === btn.dataset.previewCert);
            if (found) renderCertificateSheet(found, !isDemo, isDemo);
        });
    });

    myCertificatesList.querySelectorAll("[data-download-pdf]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const code = btn.dataset.downloadPdf;
            setButtonLoading(btn, true, "Downloading...", "Download PDF");
            try {
                await certificateService.downloadCertificatePdf(code);
            } catch (error) {
                showAlert(certAlert, "error", error.message);
            } finally {
                setButtonLoading(btn, false, "Downloading...", "Download PDF");
            }
        });
    });
}

async function loadMyCertificates() {
    certOfflineBanner.classList.add("hidden");
    clearAlert(certAlert);
    const paramCode = new URLSearchParams(window.location.search).get("code");

    if (!getAuthToken()) {
        try {
            // Check if backend is alive using public verify or events
            await certificateService.verifyCertificate(paramCode || "PING-CHECK").catch((e) => {
                if (e.status === 0) throw e;
            });
            isOfflineDemo = false;
            certGalleryBadge.textContent = "Sign In Required";
            certGalleryBadge.className = "badge badge-info";
            myCertificatesList.innerHTML = `
                <p class="section-sub">
                    Sign in to view and download your PDF certificates, or verify any certificate ID publicly on the right.
                </p>
                <div style="margin-top: 0.75rem;">
                    <a href="login.html?next=certificate.html" class="btn btn-sm btn-primary">Sign In for My Certificates</a>
                </div>
            `;
            if (paramCode) {
                certCodeInput.value = paramCode;
                await verifyCertificatePublicly(paramCode);
            }
        } catch (err) {
            if (err.status === 0) {
                isOfflineDemo = true;
                renderBackendOfflineBanner(certOfflineBanner, loadMyCertificates);
                certGalleryBadge.textContent = "DEMO DATA";
                certGalleryBadge.className = "badge badge-demo";
                renderGalleryCards(PREVIEW_DATA.certificates, true);
                renderCertificateSheet(PREVIEW_DATA.certificates[0], false, true);
            }
        }
        return;
    }

    try {
        const certs = (await certificateService.listMyCertificates()) || [];
        isOfflineDemo = false;
        myCertificateNumbers = new Set(certs.map((c) => c.certificateNumber));
        certGalleryBadge.textContent = "Verified Runs";
        certGalleryBadge.className = "badge badge-approved";
        renderGalleryCards(certs, false);

        if (paramCode) {
            certCodeInput.value = paramCode;
            await verifyCertificatePublicly(paramCode);
        } else if (certs.length) {
            renderCertificateSheet(certs[0], true, false);
        }
    } catch (error) {
        if (error.status === 0) {
            isOfflineDemo = true;
            renderBackendOfflineBanner(certOfflineBanner, loadMyCertificates);
            certGalleryBadge.textContent = "DEMO DATA";
            certGalleryBadge.className = "badge badge-demo";
            renderGalleryCards(PREVIEW_DATA.certificates, true);
            renderCertificateSheet(PREVIEW_DATA.certificates[0], false, true);
            return;
        }
        showAlert(certAlert, "error", error.message);
        myCertificatesList.innerHTML = "";
    }
}

lookupForm?.addEventListener("submit", async (event) => {
    event.preventDefault();
    const code = certCodeInput.value.trim();
    if (!code) {
        setFieldError("certCodeInput", "Enter a certificate number (e.g., SP-2026-00001).");
        return;
    }
    setFieldError("certCodeInput", "");
    await verifyCertificatePublicly(code);
});

printActiveCertBtn?.addEventListener("click", () => window.print());

downloadActivePdfBtn?.addEventListener("click", async () => {
    if (!currentCertificateNumber || !currentCertificateOwnedByUser || isOfflineDemo) return;
    clearAlert(certAlert);
    setButtonLoading(downloadActivePdfBtn, true, "Generating PDF...", "Download PDF");
    try {
        await certificateService.downloadCertificatePdf(currentCertificateNumber);
    } catch (error) {
        showAlert(certAlert, "error", error.message);
    } finally {
        setButtonLoading(downloadActivePdfBtn, false, "Generating PDF...", "Download PDF");
    }
});

initSharedLayout();
loadMyCertificates();
