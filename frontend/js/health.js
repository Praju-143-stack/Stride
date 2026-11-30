import { apiRequest } from "./api.js";
import { getApiBaseUrl, resetApiBaseUrl, setApiBaseUrl } from "./config.js";

const elements = {
    navToggle: document.getElementById("navToggle"),
    primaryNav: document.getElementById("primaryNav"),
    heroHealthBtn: document.getElementById("heroHealthBtn"),
    runProbeBtn: document.getElementById("runProbeBtn"),
    apiBaseForm: document.getElementById("apiBaseForm"),
    apiBaseInput: document.getElementById("apiBaseInput"),
    resetBaseBtn: document.getElementById("resetBaseBtn"),
    copyJsonBtn: document.getElementById("copyJsonBtn"),
    overallStatusBadge: document.getElementById("overallStatusBadge"),
    metricServiceStatus: document.getElementById("metricServiceStatus"),
    metricDbStatus: document.getElementById("metricDbStatus"),
    metricDbName: document.getElementById("metricDbName"),
    metricLatency: document.getElementById("metricLatency"),
    lastCheckedText: document.getElementById("lastCheckedText"),
    mysqlVersionText: document.getElementById("mysqlVersionText"),
    diagnosticMessageBox: document.getElementById("diagnosticMessageBox"),
    healthJsonOutput: document.getElementById("healthJsonOutput")
};

function setCheckingState(isChecking) {
    elements.heroHealthBtn.disabled = isChecking;
    elements.runProbeBtn.disabled = isChecking;
    if (isChecking) {
        elements.overallStatusBadge.textContent = "Checking...";
        elements.overallStatusBadge.className = "status-badge status-loading";
        elements.diagnosticMessageBox.className = "diagnostic-detail";
        elements.diagnosticMessageBox.textContent = `Probing ${getApiBaseUrl()}/api/health ...`;
    }
}

function renderHealthResult(result) {
    const data = result.data ?? {};
    const db = data.database ?? {};
    const isUp = result.ok && data.status === "UP";

    elements.overallStatusBadge.textContent = isUp ? "SYSTEM UP" : (data.status ?? `HTTP ${result.status}`);
    elements.overallStatusBadge.className = `status-badge ${isUp ? "status-up" : "status-down"}`;

    elements.metricServiceStatus.textContent = data.status ?? "UNKNOWN";
    elements.metricDbStatus.textContent = db.status ?? "DISCONNECTED";
    elements.metricDbName.textContent = db.databaseName ?? "—";
    elements.metricLatency.textContent = typeof db.responseTimeMs === "number" ? `${db.responseTimeMs} ms` : "—";
    elements.mysqlVersionText.textContent = db.serverVersion ? `MySQL ${db.serverVersion}` : "MySQL unreachable";
    elements.lastCheckedText.textContent = `Last checked: ${new Date().toLocaleTimeString()}`;

    elements.diagnosticMessageBox.className = `diagnostic-detail ${isUp ? "is-success" : "is-error"}`;
    elements.diagnosticMessageBox.textContent = isUp
        ? `Connected to ${data.service} and verified MySQL schema "${db.databaseName}" in ${db.responseTimeMs} ms.`
        : (db.detail ?? "Backend responded with degraded status. Check MySQL connection and credentials.");

    elements.healthJsonOutput.textContent = JSON.stringify(data, null, 2);
}

function renderErrorState(error) {
    elements.overallStatusBadge.textContent = "OFFLINE";
    elements.overallStatusBadge.className = "status-badge status-down";

    elements.metricServiceStatus.textContent = "UNREACHABLE";
    elements.metricDbStatus.textContent = "UNKNOWN";
    elements.metricDbName.textContent = "—";
    elements.metricLatency.textContent = "—";
    elements.mysqlVersionText.textContent = "MySQL —";
    elements.lastCheckedText.textContent = `Last checked: ${new Date().toLocaleTimeString()}`;

    elements.diagnosticMessageBox.className = "diagnostic-detail is-error";
    elements.diagnosticMessageBox.textContent = error.message;
    elements.healthJsonOutput.textContent = JSON.stringify({
        status: "OFFLINE",
        error: error.message
    }, null, 2);
}

async function runHealthCheck() {
    setCheckingState(true);
    try {
        const result = await apiRequest("/api/health");
        renderHealthResult(result);
    } catch (error) {
        renderErrorState(error);
    } finally {
        setCheckingState(false);
    }
}

function initNavigation() {
    elements.navToggle?.addEventListener("click", () => {
        const isOpen = elements.primaryNav.classList.toggle("is-open");
        elements.navToggle.setAttribute("aria-expanded", String(isOpen));
    });

    elements.primaryNav?.querySelectorAll("a").forEach((link) => {
        link.addEventListener("click", () => {
            elements.primaryNav.classList.remove("is-open");
            elements.navToggle.setAttribute("aria-expanded", "false");
        });
    });
}

function initControls() {
    elements.apiBaseInput.value = getApiBaseUrl();

    elements.heroHealthBtn.addEventListener("click", runHealthCheck);
    elements.runProbeBtn.addEventListener("click", runHealthCheck);

    elements.apiBaseForm.addEventListener("submit", (event) => {
        event.preventDefault();
        if (!elements.apiBaseInput.value.trim()) {
            return;
        }
        elements.apiBaseInput.value = setApiBaseUrl(elements.apiBaseInput.value);
        runHealthCheck();
    });

    elements.resetBaseBtn.addEventListener("click", () => {
        elements.apiBaseInput.value = resetApiBaseUrl();
        runHealthCheck();
    });

    elements.copyJsonBtn.addEventListener("click", async () => {
        try {
            await navigator.clipboard.writeText(elements.healthJsonOutput.textContent);
            elements.copyJsonBtn.textContent = "Copied";
            window.setTimeout(() => {
                elements.copyJsonBtn.textContent = "Copy JSON";
            }, 1500);
        } catch {
            elements.copyJsonBtn.textContent = "Copy failed";
        }
    });
}

initNavigation();
initControls();
runHealthCheck();
