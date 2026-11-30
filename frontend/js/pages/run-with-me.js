import { getAuthToken } from "../config.js";
import { buddyService } from "../services/buddy-service.js";
import { openEmergencyModal } from "../ui/emergency-modal.js";
import { closeModal, escapeHtml, formatDate, formatDateTime, getInitials, getLocalIsoDate, initSharedLayout, openModal, showAlert } from "../ui/layout.js";

const statusBox = document.getElementById("buddyStatusBox");
let cachedConnections = [];
let cachedIncoming = [];
let cachedOutgoing = [];
let cachedInvitations = [];
let cachedGroups = [];

function switchBuddyTab(tab) {
    document.querySelectorAll("[data-buddy-tab]").forEach((btn) => {
        btn.classList.toggle("is-active", btn.dataset.buddyTab === tab);
    });
    document.getElementById("buddyPanelDiscover").classList.toggle("hidden", tab !== "discover");
    document.getElementById("buddyPanelConnections").classList.toggle("hidden", tab !== "connections");
    document.getElementById("buddyPanelInvitations").classList.toggle("hidden", tab !== "invitations");
    document.getElementById("buddyPanelGroups").classList.toggle("hidden", tab !== "groups");
    document.getElementById("buddyPanelProfile").classList.toggle("hidden", tab !== "profile");
}

function renderDiscoverList(profiles) {
    const grid = document.getElementById("buddyDiscoverGrid");
    if (!profiles || !profiles.length) {
        grid.innerHTML = `<div class="panel" style="grid-column:1/-1; padding:1.5rem; text-align:center;">
            No visible running buddies match your current filters. Try widening your pace or area, or invite runners after saving your Buddy Profile!
        </div>`;
        return;
    }

    grid.innerHTML = profiles.map((p) => {
        let actionHtml = `<button type="button" class="btn btn-primary btn-sm" data-send-req="${p.userId}">Send Buddy Request</button>`;
        if (p.connectionStatus === "CONNECTED") {
            actionHtml = `<span class="badge badge-approved">CONNECTED BUDDY</span>`;
        } else if (p.connectionStatus === "PENDING_SENT") {
            actionHtml = `<button type="button" class="btn btn-outline btn-sm" data-cancel-req="${p.pendingRequestId}">Request Sent (Cancel)</button>`;
        } else if (p.connectionStatus === "PENDING_RECEIVED") {
            actionHtml = `
                <button type="button" class="btn btn-success btn-sm" data-accept-req="${p.pendingRequestId}">Accept</button>
                <button type="button" class="btn btn-ghost btn-sm" data-reject-req="${p.pendingRequestId}">Reject</button>
            `;
        }

        return `
            <article class="buddy-card">
                <div>
                    <div style="display:flex; align-items:center; gap:0.75rem; margin-bottom:0.65rem;">
                        <span class="buddy-avatar">${escapeHtml(getInitials(p.displayName))}</span>
                        <div>
                            <strong>${escapeHtml(p.displayName)}</strong>
                            <div class="text-muted" style="font-size:0.82rem;">${escapeHtml(p.cityArea)}</div>
                        </div>
                    </div>
                    <div style="display:flex; flex-wrap:wrap; gap:0.35rem; margin-bottom:0.6rem;">
                        <span class="badge badge-info">${escapeHtml(p.preferredDistance)}</span>
                        <span class="badge badge-warning">${escapeHtml(p.paceRangeLabel)}</span>
                        <span class="badge badge-eco">${escapeHtml(p.experienceLevel)}</span>
                        <span class="badge badge-info">${escapeHtml(p.preferredTime)}</span>
                    </div>
                    <div class="text-muted" style="font-size:0.82rem; margin-bottom:0.35rem;">Days: ${escapeHtml(p.preferredDays)}</div>
                    ${p.bio ? `<p class="text-muted" style="font-size:0.84rem; margin:0;">${escapeHtml(p.bio)}</p>` : ""}
                </div>
                <div class="action-group" style="justify-content:space-between; border-top:1px solid var(--border-subtle); padding-top:0.65rem;">
                    <div class="action-group">${actionHtml}</div>
                    <div class="action-group">
                        <button type="button" class="btn btn-ghost btn-sm" data-report-user="${p.userId}" data-report-name="${escapeHtml(p.displayName)}">Report</button>
                        <button type="button" class="btn btn-danger btn-sm" data-block-user="${p.userId}">Block</button>
                    </div>
                </div>
            </article>
        `;
    }).join("");

    grid.querySelectorAll("[data-send-req]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            try {
                await buddyService.sendRequest(Number(btn.dataset.sendReq), "Would love to team up for a run!");
                showAlert(statusBox, "success", "Buddy request sent!");
                await refreshAll();
            } catch (err) {
                showAlert(statusBox, "error", err.message);
            }
        });
    });

    wireRequestButtons(grid);
    wireModerationButtons(grid);
}

function wireRequestButtons(scope) {
    scope.querySelectorAll("[data-accept-req]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.acceptRequest(Number(btn.dataset.acceptReq));
            showAlert(statusBox, "success", "Buddy request accepted!");
            await refreshAll();
        });
    });
    scope.querySelectorAll("[data-reject-req]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.rejectRequest(Number(btn.dataset.rejectReq));
            await refreshAll();
        });
    });
    scope.querySelectorAll("[data-cancel-req]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.cancelRequest(Number(btn.dataset.cancelReq));
            await refreshAll();
        });
    });
}

function wireModerationButtons(scope) {
    scope.querySelectorAll("[data-block-user]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.blockUser(Number(btn.dataset.blockUser));
            showAlert(statusBox, "info", "Runner blocked. Connections and pending requests removed.");
            await refreshAll();
        });
    });
    scope.querySelectorAll("[data-report-user]").forEach((btn) => {
        btn.addEventListener("click", () => {
            document.getElementById("reportTargetUserId").value = btn.dataset.reportUser;
            document.getElementById("reportTargetName").textContent = btn.dataset.reportName || "Runner";
            openModal("reportUserModal");
        });
    });
}

function renderConnectionsAndRequests(blocks) {
    const pendingIn = cachedIncoming.filter((r) => r.status === "PENDING");
    const pendingOut = cachedOutgoing.filter((r) => r.status === "PENDING");
    document.getElementById("buddyCountsPill").textContent = `${cachedConnections.length + pendingIn.length}`;

    document.getElementById("incomingRequestsList").innerHTML = pendingIn.length
        ? pendingIn.map((r) => `
            <div class="panel" style="padding:0.75rem; margin-bottom:0.5rem; display:flex; justify-content:space-between; align-items:center; gap:0.5rem; flex-wrap:wrap;">
                <div><strong>${escapeHtml(r.senderName)}</strong> <small class="text-muted">(${escapeHtml(r.senderCity || "")})</small></div>
                <div class="action-group">
                    <button type="button" class="btn btn-sm btn-success" data-accept-req="${r.id}">Accept</button>
                    <button type="button" class="btn btn-sm btn-danger" data-reject-req="${r.id}">Reject</button>
                </div>
            </div>
        `).join("")
        : `<p class="text-muted" style="font-size:0.86rem;">No incoming buddy requests.</p>`;

    document.getElementById("outgoingRequestsList").innerHTML = pendingOut.length
        ? pendingOut.map((r) => `
            <div class="panel" style="padding:0.75rem; margin-bottom:0.5rem; display:flex; justify-content:space-between; align-items:center; gap:0.5rem; flex-wrap:wrap;">
                <div><strong>${escapeHtml(r.receiverName)}</strong> <small class="badge badge-pending">PENDING</small></div>
                <button type="button" class="btn btn-sm btn-ghost" data-cancel-req="${r.id}">Cancel</button>
            </div>
        `).join("")
        : `<p class="text-muted" style="font-size:0.86rem;">No pending sent requests.</p>`;

    wireRequestButtons(document.getElementById("buddyPanelConnections"));

    const connGrid = document.getElementById("connectedBuddiesGrid");
    connGrid.innerHTML = cachedConnections.length
        ? cachedConnections.map((b) => `
            <article class="buddy-card">
                <div>
                    <strong>${escapeHtml(b.displayName)}</strong>
                    <div class="text-muted" style="font-size:0.83rem;">${escapeHtml(b.cityArea)} · ${escapeHtml(b.preferredDistance)} · ${escapeHtml(b.paceRangeLabel)}</div>
                </div>
                <div class="action-group">
                    <button type="button" class="btn btn-sm btn-primary" data-quick-invite="${b.userId}">Invite to Run</button>
                    <button type="button" class="btn btn-sm btn-ghost" data-remove-buddy="${b.userId}">Remove</button>
                    <button type="button" class="btn btn-sm btn-danger" data-block-user="${b.userId}">Block</button>
                    <button type="button" class="btn btn-sm btn-outline" data-report-user="${b.userId}" data-report-name="${escapeHtml(b.displayName)}">Report</button>
                </div>
            </article>
        `).join("")
        : `<p class="text-muted" style="grid-column:1/-1;">No connected buddies yet. Send requests in Discover Buddies!</p>`;

    connGrid.querySelectorAll("[data-quick-invite]").forEach((btn) => {
        btn.addEventListener("click", () => {
            document.getElementById("invBuddySelect").value = btn.dataset.quickInvite;
            switchBuddyTab("invitations");
        });
    });
    connGrid.querySelectorAll("[data-remove-buddy]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.removeConnection(Number(btn.dataset.removeBuddy));
            await refreshAll();
        });
    });
    wireModerationButtons(connGrid);

    const blockEl = document.getElementById("blockedUsersList");
    blockEl.innerHTML = blocks && blocks.length
        ? blocks.map((b) => `
            <div class="panel" style="padding:0.65rem; margin-bottom:0.45rem; display:flex; justify-content:space-between; align-items:center;">
                <span>${escapeHtml(b.displayName)}</span>
                <button type="button" class="btn btn-sm btn-outline" data-unblock-user="${b.userId}">Unblock</button>
            </div>
        `).join("")
        : `<p class="text-muted" style="font-size:0.85rem;">You have not blocked any users.</p>`;

    blockEl.querySelectorAll("[data-unblock-user]").forEach((btn) => {
        btn.addEventListener("click", async () => {
            await buddyService.unblockUser(Number(btn.dataset.unblockUser));
            await refreshAll();
        });
    });
}

function renderInvitations() {
    const sel = document.getElementById("invBuddySelect");
    const current = sel.value;
    sel.innerHTML = cachedConnections.length
        ? cachedConnections.map((b) => `<option value="${b.userId}">${escapeHtml(b.displayName)} (${escapeHtml(b.cityArea)})</option>`).join("")
        : `<option value="">Connect with a buddy first</option>`;
    if (current) sel.value = current;

    const pendingCount = cachedInvitations.filter((i) => i.status === "PENDING").length;
    document.getElementById("inviteCountPill").textContent = String(pendingCount);

    const listEl = document.getElementById("invitationsList");
    if (!cachedInvitations.length) {
        listEl.innerHTML = `<p class="text-muted">No run invitations yet.</p>`;
        return;
    }

    const myId = Number(document.getElementById("myBuddyProfileForm").dataset.myUserId || 0);
    listEl.innerHTML = cachedInvitations.map((inv) => {
        const iAmReceiver = inv.receiverUserId === myId;
        const canRespond = iAmReceiver && inv.status === "PENDING";
        const canCancel = !iAmReceiver && inv.status === "PENDING";
        return `
            <div class="panel" style="padding:0.9rem; margin-bottom:0.6rem; display:flex; justify-content:space-between; align-items:center; gap:0.75rem; flex-wrap:wrap;">
                <div>
                    <strong>${escapeHtml(inv.runTitle)}</strong>
                    <span class="badge ${inv.status === "ACCEPTED" ? "badge-approved" : inv.status === "PENDING" ? "badge-pending" : "badge-rejected"}" style="margin-left:0.4rem;">${escapeHtml(inv.status)}</span>
                    <div class="text-muted" style="font-size:0.84rem;">
                        ${iAmReceiver ? `From ${escapeHtml(inv.senderName)}` : `To ${escapeHtml(inv.receiverName)}`} · ${escapeHtml(formatDate(inv.runDate))} ${escapeHtml(inv.startTime)} · Meeting: ${escapeHtml(inv.meetingPoint)} (${escapeHtml(inv.targetDistance)} @ ${escapeHtml(inv.expectedPace)})
                    </div>
                </div>
                <div class="action-group">
                    ${canRespond ? `
                        <button type="button" class="btn btn-sm btn-success" data-inv-accept="${inv.id}">Accept</button>
                        <button type="button" class="btn btn-sm btn-danger" data-inv-decline="${inv.id}">Decline</button>
                    ` : ""}
                    ${canCancel ? `<button type="button" class="btn btn-sm btn-ghost" data-inv-cancel="${inv.id}">Cancel</button>` : ""}
                </div>
            </div>
        `;
    }).join("");

    listEl.querySelectorAll("[data-inv-accept]").forEach((b) => b.addEventListener("click", async () => {
        await buddyService.acceptInvitation(Number(b.dataset.invAccept));
        await refreshAll();
    }));
    listEl.querySelectorAll("[data-inv-decline]").forEach((b) => b.addEventListener("click", async () => {
        await buddyService.declineInvitation(Number(b.dataset.invDecline));
        await refreshAll();
    }));
    listEl.querySelectorAll("[data-inv-cancel]").forEach((b) => b.addEventListener("click", async () => {
        await buddyService.cancelInvitation(Number(b.dataset.invCancel));
        await refreshAll();
    }));
}

function renderGroups() {
    const container = document.getElementById("groupRunsList");
    if (!cachedGroups.length) {
        container.innerHTML = `<div class="panel" style="padding:1.4rem; text-align:center;">No upcoming or active group runs yet. Create one above!</div>`;
        return;
    }

    const myId = Number(document.getElementById("myBuddyProfileForm").dataset.myUserId || 0);
    container.innerHTML = cachedGroups.map((g) => {
        const isCreator = g.creatorId === myId;
        const active = g.status === "ACTIVE";
        const memberHtml = (g.members || []).map((m) => `
            <span class="badge ${m.liveLocationConsent && active ? "badge-approved" : "badge-info"}">
                ${escapeHtml(m.displayName)} (${escapeHtml(m.role)})
                ${m.liveLocationConsent && active && m.lastLat != null ? `· Live ${m.lastLat.toFixed(4)},${m.lastLng.toFixed(4)}` : ""}
            </span>
        `).join(" ");

        return `
            <article class="panel" style="padding:1.15rem; margin-bottom:0.9rem;">
                <div style="display:flex; justify-content:space-between; align-items:flex-start; gap:0.75rem; flex-wrap:wrap;">
                    <div>
                        <h3 style="margin-bottom:0.2rem;">${escapeHtml(g.title)}</h3>
                        <div class="text-muted" style="font-size:0.85rem;">
                            Host: ${escapeHtml(g.creatorName)} · ${escapeHtml(formatDate(g.runDate))} ${escapeHtml(g.startTime)} · Area: ${escapeHtml(g.cityArea)} · Meeting: <strong>${escapeHtml(g.meetingPoint)}</strong>
                        </div>
                        <div class="text-muted" style="font-size:0.84rem; margin-top:0.2rem;">
                            Distance: ${escapeHtml(g.targetDistance)} · Pace: ${escapeHtml(g.expectedPace)} · Members: ${g.memberCount}/${g.maxMembers}
                            ${g.plannedRouteSummary ? ` · Route: ${escapeHtml(g.plannedRouteSummary)}` : ""}
                        </div>
                    </div>
                    <div class="action-group">
                        <span class="badge ${active ? "badge-approved" : g.status === "UPCOMING" ? "badge-warning" : "badge-info"}">${escapeHtml(g.status)}</span>
                        <span class="badge badge-info">${escapeHtml(g.visibility)}</span>
                    </div>
                </div>

                <div style="margin:0.75rem 0; display:flex; flex-wrap:wrap; gap:0.4rem;">${memberHtml}</div>

                <div class="action-group" style="justify-content:space-between; border-top:1px solid var(--border-subtle); padding-top:0.75rem;">
                    <div class="action-group">
                        ${!g.joinedByMe && (g.status === "UPCOMING" || g.status === "ACTIVE") && g.visibility === "PUBLIC"
                            ? `<button type="button" class="btn btn-primary btn-sm" data-join-grp="${g.id}">Join Group Run</button>` : ""}
                        ${g.joinedByMe && !isCreator
                            ? `<button type="button" class="btn btn-outline btn-sm" data-leave-grp="${g.id}">Leave Group</button>` : ""}
                        ${isCreator && g.status === "UPCOMING"
                            ? `<button type="button" class="btn btn-primary btn-sm" data-grp-status="${g.id}" data-next-status="ACTIVE">Start Active Group Run</button>` : ""}
                        ${isCreator && active
                            ? `<button type="button" class="btn btn-success btn-sm" data-grp-status="${g.id}" data-next-status="COMPLETED">Complete Group Run</button>` : ""}
                        ${isCreator && (g.status === "UPCOMING" || active)
                            ? `<button type="button" class="btn btn-danger btn-sm" data-grp-status="${g.id}" data-next-status="CANCELLED">Cancel Run</button>` : ""}
                    </div>
                    ${g.joinedByMe && active ? `
                        <label class="checkbox-label">
                            <input type="checkbox" data-grp-consent="${g.id}" ${g.myLiveLocationConsent ? "checked" : ""}>
                            <span>Opt-In Live Buddy Location Sharing (while Active)</span>
                        </label>
                    ` : ""}
                </div>
            </article>
        `;
    }).join("");

    container.querySelectorAll("[data-join-grp]").forEach((b) => b.addEventListener("click", async () => {
        try {
            await buddyService.joinGroup(Number(b.dataset.joinGrp));
            showAlert(statusBox, "success", "Joined group run! Opt-in live location sharing starts OFF by default.");
            await refreshAll();
        } catch (err) {
            showAlert(statusBox, "error", err.message);
        }
    }));
    container.querySelectorAll("[data-leave-grp]").forEach((b) => b.addEventListener("click", async () => {
        await buddyService.leaveGroup(Number(b.dataset.leaveGrp));
        await refreshAll();
    }));
    container.querySelectorAll("[data-grp-status]").forEach((b) => b.addEventListener("click", async () => {
        await buddyService.updateGroupStatus(Number(b.dataset.grpStatus), b.dataset.nextStatus);
        await refreshAll();
    }));
    container.querySelectorAll("[data-grp-consent]").forEach((chk) => chk.addEventListener("change", async () => {
        const groupId = Number(chk.dataset.grpConsent);
        if (!chk.checked) {
            await buddyService.updateGroupLiveLocation(groupId, { consentToShare: false, latitude: null, longitude: null });
            showAlert(statusBox, "info", "Group live location sharing disabled and coordinates cleared.");
            await refreshAll();
            return;
        }
        if (!navigator.geolocation) {
            chk.checked = false;
            showAlert(statusBox, "error", "Browser Geolocation unavailable.");
            return;
        }
        navigator.geolocation.getCurrentPosition(
            async (pos) => {
                await buddyService.updateGroupLiveLocation(groupId, {
                    consentToShare: true,
                    latitude: Number(pos.coords.latitude.toFixed(6)),
                    longitude: Number(pos.coords.longitude.toFixed(6))
                });
                showAlert(statusBox, "success", "Opt-in group live location enabled for this active run.");
                await refreshAll();
            },
            () => {
                chk.checked = false;
                showAlert(statusBox, "error", "Location permission denied; group live location remains off.");
            },
            { enableHighAccuracy: true, timeout: 10000 }
        );
    }));
}

async function loadMyProfile() {
    const profile = await buddyService.getMyProfile();
    const form = document.getElementById("myBuddyProfileForm");
    form.dataset.myUserId = profile.userId || 0;
    document.getElementById("bpDisplayName").value = profile.displayName || "";
    document.getElementById("bpCityArea").value = profile.cityArea || "";
    document.getElementById("bpDistance").value = profile.preferredDistance || "5 km";
    document.getElementById("bpPaceLabel").value = profile.paceRangeLabel || "5:30 - 6:30 /km";
    document.getElementById("bpMinPace").value = profile.minPaceMinKm ?? 5.3;
    document.getElementById("bpMaxPace").value = profile.maxPaceMinKm ?? 6.3;
    document.getElementById("bpExperience").value = profile.experienceLevel || "INTERMEDIATE";
    document.getElementById("bpPreferredTime").value = profile.preferredTime || "MORNING";
    document.getElementById("bpPreferredDays").value = profile.preferredDays || "Tue, Thu, Sat";
    document.getElementById("bpBio").value = profile.bio || "";
    document.getElementById("bpVisible").checked = Boolean(profile.visible);
}

async function runDiscoverQuery() {
    const list = await buddyService.discover({
        cityArea: document.getElementById("bfCityArea").value,
        distance: document.getElementById("bfDistance").value,
        preferredTime: document.getElementById("bfTime").value,
        experienceLevel: document.getElementById("bfExperience").value,
        minPace: document.getElementById("bfMinPace").value,
        maxPace: document.getElementById("bfMaxPace").value
    });
    renderDiscoverList(list);
}

async function refreshAll() {
    if (!getAuthToken()) {
        showAlert(statusBox, "info", "Sign in to discover pace-matched runners, send buddy requests, or join Group Runs.");
        const signInMsg = `<div class="panel"><p class="text-muted" style="margin:0;">Please <a href="login.html" style="color:var(--accent-orange); font-weight:600;">log in</a> or <a href="register.html" style="color:var(--accent-orange); font-weight:600;">register</a> to use Run With Me Buddy features.</p></div>`;
        document.getElementById("buddyDiscoverGrid").innerHTML = signInMsg;
        document.getElementById("incomingRequestsList").innerHTML = `<p class="text-muted">Sign in to view incoming requests.</p>`;
        document.getElementById("outgoingRequestsList").innerHTML = `<p class="text-muted">Sign in to view outgoing requests.</p>`;
        document.getElementById("connectedBuddiesGrid").innerHTML = signInMsg;
        document.getElementById("blockedUsersList").innerHTML = `<p class="text-muted">Sign in to manage blocked accounts.</p>`;
        document.getElementById("invitationsList").innerHTML = `<p class="text-muted">Sign in to view run invitations.</p>`;
        document.getElementById("groupRunsList").innerHTML = signInMsg;
        return;
    }
    try {
        await loadMyProfile();
        const [_, incoming, outgoing, connections, blocks, invitations, groups] = await Promise.all([
            runDiscoverQuery(),
            buddyService.listIncomingRequests(),
            buddyService.listOutgoingRequests(),
            buddyService.listConnections(),
            buddyService.listBlocks(),
            buddyService.listInvitations(),
            buddyService.listGroups()
        ]);
        cachedIncoming = incoming || [];
        cachedOutgoing = outgoing || [];
        cachedConnections = connections || [];
        cachedInvitations = invitations || [];
        cachedGroups = groups || [];

        renderConnectionsAndRequests(blocks || []);
        renderInvitations();
        renderGroups();
    } catch (err) {
        showAlert(statusBox, "error", err.message || "Could not load Run With Me data.");
    }
}

document.addEventListener("DOMContentLoaded", async () => {
    initSharedLayout();
    const today = getLocalIsoDate();
    document.getElementById("invRunDate").value = today;
    document.getElementById("grpDate").value = today;

    document.querySelectorAll("[data-buddy-tab]").forEach((btn) => {
        btn.addEventListener("click", () => switchBuddyTab(btn.dataset.buddyTab));
    });
    document.getElementById("buddyEmergencyBtn")?.addEventListener("click", () => openEmergencyModal());

    document.getElementById("buddyFilterForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        await runDiscoverQuery();
    });
    document.getElementById("bfResetBtn")?.addEventListener("click", async () => {
        document.getElementById("buddyFilterForm").reset();
        await runDiscoverQuery();
    });

    document.getElementById("myBuddyProfileForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            await buddyService.upsertMyProfile({
                displayName: document.getElementById("bpDisplayName").value.trim(),
                cityArea: document.getElementById("bpCityArea").value.trim(),
                preferredDistance: document.getElementById("bpDistance").value,
                paceRangeLabel: document.getElementById("bpPaceLabel").value.trim(),
                minPaceMinKm: Number(document.getElementById("bpMinPace").value),
                maxPaceMinKm: Number(document.getElementById("bpMaxPace").value),
                experienceLevel: document.getElementById("bpExperience").value,
                preferredTime: document.getElementById("bpPreferredTime").value,
                preferredDays: document.getElementById("bpPreferredDays").value.trim(),
                bio: document.getElementById("bpBio").value.trim(),
                visible: document.getElementById("bpVisible").checked
            });
            showAlert(statusBox, "success", "Buddy profile saved!");
            await refreshAll();
        } catch (err) {
            showAlert(statusBox, "error", err.message);
        }
    });

    document.getElementById("sendInviteForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        const receiverUserId = Number(document.getElementById("invBuddySelect").value);
        if (!receiverUserId) {
            showAlert(statusBox, "error", "Connect with a running buddy before sending invitations.");
            return;
        }
        try {
            await buddyService.sendInvitation({
                receiverUserId,
                runTitle: document.getElementById("invRunTitle").value.trim(),
                runDate: document.getElementById("invRunDate").value,
                startTime: document.getElementById("invStartTime").value,
                meetingPoint: document.getElementById("invMeetingPoint").value.trim(),
                targetDistance: document.getElementById("invTargetDistance").value.trim(),
                expectedPace: document.getElementById("invExpectedPace").value.trim(),
                visibility: document.getElementById("invVisibility").value
            });
            showAlert(statusBox, "success", "Run invitation sent!");
            e.target.reset();
            document.getElementById("invRunDate").value = today;
            await refreshAll();
        } catch (err) {
            showAlert(statusBox, "error", err.message);
        }
    });

    document.getElementById("createGroupForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            await buddyService.createGroup({
                title: document.getElementById("grpTitle").value.trim(),
                runDate: document.getElementById("grpDate").value,
                startTime: document.getElementById("grpTime").value,
                meetingPoint: document.getElementById("grpMeetingPoint").value.trim(),
                cityArea: document.getElementById("grpCityArea").value.trim(),
                targetDistance: document.getElementById("grpDistance").value.trim(),
                expectedPace: document.getElementById("grpPace").value.trim(),
                maxMembers: Number(document.getElementById("grpMaxMembers").value),
                visibility: document.getElementById("grpVisibility").value,
                plannedRouteSummary: document.getElementById("grpRouteSummary").value.trim()
            });
            showAlert(statusBox, "success", "Group run scheduled!");
            e.target.reset();
            document.getElementById("grpDate").value = today;
            await refreshAll();
        } catch (err) {
            showAlert(statusBox, "error", err.message);
        }
    });

    document.getElementById("closeReportModalBtn")?.addEventListener("click", () => closeModal("reportUserModal"));
    document.getElementById("cancelReportBtn")?.addEventListener("click", () => closeModal("reportUserModal"));
    document.getElementById("reportUserForm")?.addEventListener("submit", async (e) => {
        e.preventDefault();
        try {
            await buddyService.reportUser({
                reportedUserId: Number(document.getElementById("reportTargetUserId").value),
                reason: document.getElementById("reportReasonSelect").value,
                details: document.getElementById("reportDetailsInput").value.trim()
            });
            closeModal("reportUserModal");
            e.target.reset();
            showAlert(statusBox, "success", "Safety report submitted to StridePulse administrators.");
        } catch (err) {
            showAlert(statusBox, "error", err.message);
        }
    });

    await refreshAll();
});
