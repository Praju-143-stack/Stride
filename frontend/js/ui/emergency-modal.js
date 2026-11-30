import { getApiBaseUrl, getAuthToken } from "../config.js";
import { safetyService } from "../services/safety-service.js";
import { escapeHtml, formatDateTime, openModal, closeModal, setStatusBox } from "./layout.js";

let activeModalContext = {
    gpsRunId: null,
    currentLocation: null,
    onEmergencyStatusChanged: null,
    config: null,
    contacts: [],
    incidents: []
};

function ensureEmergencyModalDom() {
    if (document.getElementById("runSafeEmergencyModal")) return;

    const modalHtml = `
        <div class="modal-backdrop hidden" id="runSafeEmergencyModal" role="dialog" aria-modal="true" aria-labelledby="runSafeEmergencyHeading">
            <div class="modal-dialog modal-dialog-wide emergency-modal-shell">
                <div class="modal-header">
                    <div>
                        <span class="badge badge-danger">RUNSAFE EMERGENCY &amp; MEDICAL SUPPORT</span>
                        <h3 id="runSafeEmergencyHeading" style="margin-top:0.35rem;">Do you need emergency assistance?</h3>
                    </div>
                    <button type="button" class="btn btn-sm btn-ghost" id="closeRunSafeEmergencyBtn" aria-label="Close emergency panel">&times;</button>
                </div>

                <div class="pill-tabs" style="margin-bottom:0.85rem;">
                    <button type="button" class="pill-tab is-active" data-em-tab="help">Emergency Help</button>
                    <button type="button" class="pill-tab" data-em-tab="contacts">Emergency Contacts (ICE)</button>
                    <button type="button" class="pill-tab" data-em-tab="medical">Medical First-Aid Guide</button>
                </div>

                <div id="runSafeEmergencyStatus" class="status-box hidden" aria-live="polite"></div>

                <section id="emTabHelp">
                    <div class="emergency-notice-box" id="emConfigDisclaimer"></div>

                    <div class="emergency-call-grid">
                        <div class="panel emergency-action-card">
                            <span class="kicker">Local Emergency Number</span>
                            <strong id="emEmergencyDialNumber" class="kpi-num">112</strong>
                            <p class="text-muted" id="emRegionLabel" style="font-size:0.82rem;">Regional emergency services</p>
                            <a href="tel:112" class="btn btn-danger btn-block" id="emCallServiceBtn">Call Emergency Services</a>
                        </div>
                        <div class="panel emergency-action-card">
                            <span class="kicker">Medical Ambulance</span>
                            <strong id="emAmbulanceDialNumber" class="kpi-num">108</strong>
                            <p class="text-muted" style="font-size:0.82rem;">Manual dial fallback shown if desktop browser blocks tel:</p>
                            <a href="tel:108" class="btn btn-primary btn-block" id="emCallAmbulanceBtn">Call Ambulance</a>
                        </div>
                        <div class="panel emergency-action-card" id="emPrimaryContactCard">
                            <span class="kicker">Primary Emergency Contact</span>
                            <strong id="emPrimaryIceName">Not saved yet</strong>
                            <p class="text-muted" id="emPrimaryIcePhone" style="font-size:0.82rem;">Add an ICE contact in the tab above</p>
                            <a href="#" class="btn btn-outline btn-block hidden" id="emCallIceBtn">Call Emergency Contact</a>
                            <button type="button" class="btn btn-outline btn-block" id="emGoToIceTabBtn">Manage ICE Contacts</button>
                        </div>
                    </div>

                    <div class="panel" style="margin-top:0.85rem; padding:1rem;">
                        <h4 style="margin-bottom:0.35rem;">Explicit Consent — Share Live Emergency Location</h4>
                        <p class="text-muted" style="font-size:0.85rem;">
                            Location sharing only activates after your explicit confirmation below. A secure view-only token link and copyable emergency message will be generated for your emergency contact or responders. StridePulse does not send automatic SMS silently.
                        </p>
                        <div class="form-row" style="margin-top:0.65rem;">
                            <label class="checkbox-label">
                                <input type="checkbox" id="emShareConsentChk">
                                <span>I explicitly consent to record and share my current GPS coordinates for emergency assistance.</span>
                            </label>
                        </div>
                        <div class="form-row" style="margin-top:0.5rem;">
                            <input type="text" id="emShareNotes" class="form-control" maxlength="500" placeholder="Optional note for responders (e.g., landmark, dizziness, trail mile 4)">
                        </div>
                        <div class="action-group" style="margin-top:0.75rem;">
                            <button type="button" class="btn btn-danger" id="emShareLocationBtn">Share Live Location Now</button>
                            <button type="button" class="btn btn-ghost hidden" id="emStopSharingBtn">Stop Sharing Location</button>
                            <button type="button" class="btn btn-outline hidden" id="emResolveIncidentBtn">Mark Emergency Resolved</button>
                        </div>
                        <div id="emActiveShareSummary" class="panel hidden" style="margin-top:0.75rem; padding:0.85rem; background: rgba(239,68,68,0.08); border-color: rgba(239,68,68,0.35);"></div>
                    </div>
                </section>

                <section id="emTabContacts" class="hidden">
                    <form id="emContactForm" class="panel" style="padding:1rem; margin-bottom:0.85rem;" novalidate>
                        <h4 style="margin-bottom:0.5rem;">Add Private Emergency Contact (ICE)</h4>
                        <p class="text-muted" style="font-size:0.82rem; margin-bottom:0.65rem;">
                            Only your account can view or dial your emergency contacts. Admins and buddies cannot see this list.
                        </p>
                        <div class="form-grid-3">
                            <div class="form-group">
                                <label for="emIceNameInput">Full Name *</label>
                                <input type="text" id="emIceNameInput" class="form-control" required maxlength="120" placeholder="e.g., Priya Nair">
                            </div>
                            <div class="form-group">
                                <label for="emIceRelInput">Relationship *</label>
                                <input type="text" id="emIceRelInput" class="form-control" required maxlength="60" placeholder="Spouse, Parent, Friend">
                            </div>
                            <div class="form-group">
                                <label for="emIcePhoneInput">Phone Number *</label>
                                <input type="tel" id="emIcePhoneInput" class="form-control" required maxlength="25" placeholder="+91 98765 43210">
                            </div>
                        </div>
                        <div class="action-group" style="justify-content:space-between; margin-top:0.65rem;">
                            <label class="checkbox-label">
                                <input type="checkbox" id="emIcePrimaryInput">
                                <span>Set as Primary ICE Contact</span>
                            </label>
                            <button type="submit" class="btn btn-primary btn-sm" id="emSaveIceBtn">Save Contact</button>
                        </div>
                    </form>
                    <div id="emContactsList"></div>
                </section>

                <section id="emTabMedical" class="hidden">
                    <div id="emMedicalGuideContent" class="medical-guide-grid"></div>
                </section>
            </div>
        </div>
    `;

    document.body.insertAdjacentHTML("beforeend", modalHtml);

    document.getElementById("closeRunSafeEmergencyBtn")?.addEventListener("click", () => closeModal("runSafeEmergencyModal"));
    document.querySelectorAll("[data-em-tab]").forEach((btn) => {
        btn.addEventListener("click", () => switchEmergencyTab(btn.dataset.emTab));
    });
    document.getElementById("emGoToIceTabBtn")?.addEventListener("click", () => switchEmergencyTab("contacts"));
    document.getElementById("emCallServiceBtn")?.addEventListener("click", () => logCallTrigger("CALL_EMERGENCY"));
    document.getElementById("emCallAmbulanceBtn")?.addEventListener("click", () => logCallTrigger("CALL_AMBULANCE"));
    document.getElementById("emCallIceBtn")?.addEventListener("click", () => logCallTrigger("CONTACT_ICE"));
    document.getElementById("emShareLocationBtn")?.addEventListener("click", handleShareLocation);
    document.getElementById("emStopSharingBtn")?.addEventListener("click", handleStopSharing);
    document.getElementById("emResolveIncidentBtn")?.addEventListener("click", handleResolveIncident);
    document.getElementById("emContactForm")?.addEventListener("submit", handleAddContact);
}

function switchEmergencyTab(tab) {
    document.querySelectorAll("[data-em-tab]").forEach((b) => {
        b.classList.toggle("is-active", b.dataset.emTab === tab);
    });
    document.getElementById("emTabHelp")?.classList.toggle("hidden", tab !== "help");
    document.getElementById("emTabContacts")?.classList.toggle("hidden", tab !== "contacts");
    document.getElementById("emTabMedical")?.classList.toggle("hidden", tab !== "medical");
}

function showEmStatus(message, type = "info") {
    setStatusBox(document.getElementById("runSafeEmergencyStatus"), message, type);
}

async function logCallTrigger(actionType) {
    if (!getAuthToken()) return;
    try {
        const inc = await safetyService.triggerEmergency({
            gpsRunId: activeModalContext.gpsRunId || null,
            actionType,
            consentToShareLocation: false,
            notes: `Dial action initiated (${actionType})`
        });
        activeModalContext.incidents.unshift(inc);
        if (typeof activeModalContext.onEmergencyStatusChanged === "function" && activeModalContext.gpsRunId) {
            activeModalContext.onEmergencyStatusChanged("ASSISTANCE_REQUESTED");
        }
        renderActiveShareState();
    } catch {
        // Never block native tel: dialing if API logging fails offline
    }
}

function resolveBrowserPosition() {
    return new Promise((resolve, reject) => {
        if (activeModalContext.currentLocation && Number.isFinite(activeModalContext.currentLocation.lat)) {
            resolve(activeModalContext.currentLocation);
            return;
        }
        if (!navigator.geolocation) {
            reject(new Error("Browser geolocation is unavailable on this device."));
            return;
        }
        navigator.geolocation.getCurrentPosition(
            (pos) => resolve({
                lat: Number(pos.coords.latitude.toFixed(6)),
                lng: Number(pos.coords.longitude.toFixed(6)),
                accuracy: Math.round(pos.coords.accuracy || 25)
            }),
            (err) => reject(new Error(err.message || "Unable to read GPS coordinates. Allow location access and retry.")),
            { enableHighAccuracy: true, timeout: 10000, maximumAge: 10000 }
        );
    });
}

async function handleShareLocation() {
    const consent = document.getElementById("emShareConsentChk")?.checked;
    if (!consent) {
        showEmStatus("Please tick the explicit location consent checkbox before sharing coordinates.", "error");
        return;
    }
    if (!getAuthToken()) {
        showEmStatus("Sign in to generate a live emergency location share link.", "error");
        return;
    }

    const btn = document.getElementById("emShareLocationBtn");
    btn.disabled = true;
    btn.textContent = "Acquiring GPS...";
    try {
        const pos = await resolveBrowserPosition();
        const notes = document.getElementById("emShareNotes")?.value.trim() || "";
        const incident = await safetyService.triggerEmergency({
            gpsRunId: activeModalContext.gpsRunId || null,
            actionType: "SHARE_LOCATION",
            consentToShareLocation: true,
            latitude: pos.lat,
            longitude: pos.lng,
            accuracyMeters: pos.accuracy || 20,
            notes
        });
        activeModalContext.incidents.unshift(incident);
        if (typeof activeModalContext.onEmergencyStatusChanged === "function" && activeModalContext.gpsRunId) {
            activeModalContext.onEmergencyStatusChanged("ASSISTANCE_REQUESTED");
        }
        renderActiveShareState();
        showEmStatus("Live location share link created. Use SMS or Copy below to send it to your contact.", "success");
    } catch (err) {
        showEmStatus(err.message || "Could not share live location.", "error");
    } finally {
        btn.disabled = false;
        btn.textContent = "Share Live Location Now";
    }
}

async function handleStopSharing() {
    const active = activeModalContext.incidents.find((i) => i.locationSharingActive);
    if (!active) return;
    try {
        const updated = await safetyService.stopSharing(active.id);
        activeModalContext.incidents = activeModalContext.incidents.map((i) => i.id === updated.id ? updated : i);
        renderActiveShareState();
        showEmStatus("Live location sharing stopped. The public share token is now deactivated.", "info");
    } catch (err) {
        showEmStatus(err.message || "Unable to stop sharing.", "error");
    }
}

async function handleResolveIncident() {
    const openInc = activeModalContext.incidents.find((i) => i.status !== "EMERGENCY_RESOLVED");
    if (!openInc) return;
    try {
        const updated = await safetyService.resolveIncident(openInc.id);
        activeModalContext.incidents = activeModalContext.incidents.map((i) => i.id === updated.id ? updated : i);
        if (typeof activeModalContext.onEmergencyStatusChanged === "function" && activeModalContext.gpsRunId) {
            activeModalContext.onEmergencyStatusChanged("EMERGENCY_RESOLVED");
        }
        renderActiveShareState();
        showEmStatus("Emergency status marked as RESOLVED and active location sharing closed.", "success");
    } catch (err) {
        showEmStatus(err.message || "Unable to mark resolved.", "error");
    }
}

async function handleAddContact(e) {
    e.preventDefault();
    if (!getAuthToken()) {
        showEmStatus("Please sign in to save personal emergency contacts.", "error");
        return;
    }
    const payload = {
        contactName: document.getElementById("emIceNameInput").value.trim(),
        relationship: document.getElementById("emIceRelInput").value.trim(),
        phoneNumber: document.getElementById("emIcePhoneInput").value.trim(),
        primary: document.getElementById("emIcePrimaryInput").checked
    };
    if (!payload.contactName || !payload.relationship || !payload.phoneNumber) {
        showEmStatus("Name, relationship, and phone number are required.", "error");
        return;
    }
    try {
        await safetyService.addContact(payload);
        e.target.reset();
        await reloadSafetyState();
        showEmStatus("Emergency contact saved securely.", "success");
    } catch (err) {
        showEmStatus(err.message || "Could not save contact.", "error");
    }
}

function renderConfigAndMedical() {
    const cfg = activeModalContext.config || {
        regionLabel: "India (Configurable)",
        emergencyServiceNumber: "112",
        ambulanceNumber: "108",
        availabilityNotice: "Verify local emergency numbers for your current country or race location.",
        firstAidGuidance: "Stop running, find shade, sit or lie down safely.",
        heatExhaustionSigns: "Heavy sweating, dizziness, nausea, cramping.",
        dehydrationSigns: "Dry mouth, extreme thirst, dizziness.",
        whenToStop: "Chest pain, severe breathlessness, fainting, confusion.",
        seekHelpGuidance: "General safety information only — not a medical diagnosis. Contact medical professionals if unsure.",
        emergencyInstructions: "Dial emergency services and share your location."
    };

    document.getElementById("emRegionLabel").textContent = cfg.regionLabel;
    document.getElementById("emEmergencyDialNumber").textContent = cfg.emergencyServiceNumber;
    document.getElementById("emAmbulanceDialNumber").textContent = cfg.ambulanceNumber;
    document.getElementById("emCallServiceBtn").href = `tel:${cfg.emergencyServiceNumber}`;
    document.getElementById("emCallAmbulanceBtn").href = `tel:${cfg.ambulanceNumber}`;
    document.getElementById("emConfigDisclaimer").innerHTML = `
        <strong>Regional Notice:</strong> ${escapeHtml(cfg.availabilityNotice)}
    `;

    document.getElementById("emMedicalGuideContent").innerHTML = `
        <div class="panel" style="padding:0.9rem;"><h4>General First Aid</h4><p class="text-muted">${escapeHtml(cfg.firstAidGuidance)}</p></div>
        <div class="panel" style="padding:0.9rem;"><h4>Heat Exhaustion Signs</h4><p class="text-muted">${escapeHtml(cfg.heatExhaustionSigns)}</p></div>
        <div class="panel" style="padding:0.9rem;"><h4>Dehydration Signs</h4><p class="text-muted">${escapeHtml(cfg.dehydrationSigns)}</p></div>
        <div class="panel" style="padding:0.9rem; border-color: rgba(239,68,68,0.35);"><h4>When To Stop Immediately</h4><p class="text-muted">${escapeHtml(cfg.whenToStop)}</p></div>
        <div class="panel" style="padding:0.9rem;"><h4>Emergency Instructions</h4><p class="text-muted">${escapeHtml(cfg.emergencyInstructions)}</p></div>
        <div class="panel" style="padding:0.9rem;"><h4>Disclaimer</h4><p class="text-muted">${escapeHtml(cfg.seekHelpGuidance)}</p></div>
    `;
}

function renderContacts() {
    const contacts = activeModalContext.contacts || [];
    const primary = contacts.find((c) => c.primary) || contacts[0];
    const nameEl = document.getElementById("emPrimaryIceName");
    const phoneEl = document.getElementById("emPrimaryIcePhone");
    const callBtn = document.getElementById("emCallIceBtn");
    const manageBtn = document.getElementById("emGoToIceTabBtn");

    if (primary) {
        nameEl.textContent = primary.contactName;
        phoneEl.textContent = `${primary.relationship} · ${primary.phoneNumber}`;
        callBtn.href = `tel:${primary.phoneNumber.replace(/\s+/g, "")}`;
        callBtn.classList.remove("hidden");
        manageBtn.classList.add("hidden");
    } else {
        nameEl.textContent = "No ICE Contact Saved";
        phoneEl.textContent = "Add a trusted person in the Emergency Contacts tab.";
        callBtn.classList.add("hidden");
        manageBtn.classList.remove("hidden");
    }

    const listEl = document.getElementById("emContactsList");
    if (!contacts.length) {
        listEl.innerHTML = `<div class="empty-state">No emergency contacts saved on your account yet.</div>`;
        return;
    }

    listEl.innerHTML = contacts.map((c) => `
        <div class="panel" style="padding:0.85rem; margin-bottom:0.55rem; display:flex; justify-content:space-between; align-items:center; gap:0.75rem; flex-wrap:wrap;">
            <div>
                <strong>${escapeHtml(c.contactName)}</strong>
                ${c.primary ? `<span class="badge badge-warning" style="margin-left:0.35rem;">PRIMARY ICE</span>` : ""}
                <div class="text-muted" style="font-size:0.84rem;">${escapeHtml(c.relationship)} · <code>${escapeHtml(c.phoneNumber)}</code></div>
            </div>
            <div class="action-group">
                <a href="tel:${escapeHtml(c.phoneNumber.replace(/\s+/g, ""))}" class="btn btn-sm btn-primary">Call</a>
                ${!c.primary ? `<button type="button" class="btn btn-sm btn-outline" data-ice-primary="${c.id}">Make Primary</button>` : ""}
                <button type="button" class="btn btn-sm btn-danger" data-ice-del="${c.id}">Remove</button>
            </div>
        </div>
    `).join("");

    listEl.querySelectorAll("[data-ice-primary]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            const target = contacts.find((x) => String(x.id) === btn.dataset.icePrimary);
            if (!target) return;
            await safetyService.updateContact(target.id, {
                contactName: target.contactName,
                relationship: target.relationship,
                phoneNumber: target.phoneNumber,
                primary: true
            });
            await reloadSafetyState();
        });
    });

    listEl.querySelectorAll("[data-ice-del]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await safetyService.deleteContact(btn.dataset.iceDel);
            await reloadSafetyState();
        });
    });
}

function renderActiveShareState() {
    const activeShare = activeModalContext.incidents.find((i) => i.locationSharingActive);
    const openInc = activeModalContext.incidents.find((i) => i.status !== "EMERGENCY_RESOLVED");
    const box = document.getElementById("emActiveShareSummary");
    const stopBtn = document.getElementById("emStopSharingBtn");
    const resolveBtn = document.getElementById("emResolveIncidentBtn");

    stopBtn.classList.toggle("hidden", !activeShare);
    resolveBtn.classList.toggle("hidden", !openInc);

    if (!activeShare) {
        box.classList.add("hidden");
        box.innerHTML = "";
        return;
    }

    const shareUrl = `${getApiBaseUrl()}/api/safety/share/${activeShare.shareToken}`;
    const mapsUrl = `https://maps.google.com/?q=${activeShare.sharedLatitude},${activeShare.sharedLongitude}`;
    const primaryIce = (activeModalContext.contacts || []).find((c) => c.primary) || activeModalContext.contacts?.[0];
    const smsText = `EMERGENCY ASSISTANCE REQUEST: My GPS location is ${activeShare.sharedLatitude}, ${activeShare.sharedLongitude} (±${activeShare.locationAccuracyM || "?"}m). Map: ${mapsUrl} | Live Share: ${shareUrl}`;
    const smsHref = primaryIce
        ? `sms:${encodeURIComponent(primaryIce.phoneNumber)}?body=${encodeURIComponent(smsText)}`
        : `sms:?body=${encodeURIComponent(smsText)}`;

    box.classList.remove("hidden");
    box.innerHTML = `
        <div><strong>Live Emergency Location Active</strong> · Shared at ${escapeHtml(formatDateTime(activeShare.requestedAt))}</div>
        <div class="text-muted" style="font-size:0.84rem; margin:0.35rem 0;">
            Coordinates: <code>${activeShare.sharedLatitude}, ${activeShare.sharedLongitude}</code> (±${activeShare.locationAccuracyM || "?"}m)
        </div>
        <div class="action-group" style="margin-top:0.5rem;">
            <a href="${escapeHtml(smsHref)}" class="btn btn-sm btn-primary">Open SMS App (Manual Fallback)</a>
            <button type="button" class="btn btn-sm btn-outline" id="emCopyShareMsgBtn">Copy Emergency Message &amp; Link</button>
            <a href="${escapeHtml(mapsUrl)}" target="_blank" rel="noopener" class="btn btn-sm btn-ghost">Open Map Coordinates</a>
        </div>
    `;

    document.getElementById("emCopyShareMsgBtn")?.addEventListener("click", async () => {
        try {
            await navigator.clipboard.writeText(smsText);
            showEmStatus("Emergency coordinates and share link copied to clipboard.", "success");
        } catch {
            showEmStatus(smsText, "info");
        }
    });
}

async function reloadSafetyState() {
    try {
        activeModalContext.config = await safetyService.getConfig();
    } catch {
        // keep defaults
    }
    if (getAuthToken()) {
        try {
            const [contacts, incidents] = await Promise.all([
                safetyService.listContacts(),
                safetyService.listMyIncidents()
            ]);
            activeModalContext.contacts = contacts || [];
            activeModalContext.incidents = incidents || [];
        } catch {
            activeModalContext.contacts = [];
            activeModalContext.incidents = [];
        }
    }
    renderConfigAndMedical();
    renderContacts();
    renderActiveShareState();
}

export async function openEmergencyModal({ gpsRunId = null, currentLocation = null, onEmergencyStatusChanged = null, initialTab = "help" } = {}) {
    ensureEmergencyModalDom();
    activeModalContext.gpsRunId = gpsRunId;
    activeModalContext.currentLocation = currentLocation;
    activeModalContext.onEmergencyStatusChanged = onEmergencyStatusChanged;
    switchEmergencyTab(initialTab);
    setStatusBox(document.getElementById("runSafeEmergencyStatus"), "", "info");
    openModal("runSafeEmergencyModal");
    await reloadSafetyState();
}
