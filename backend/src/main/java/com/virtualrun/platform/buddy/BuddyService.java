package com.virtualrun.platform.buddy;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.buddy.dto.AdminReportResponse;
import com.virtualrun.platform.buddy.dto.BuddyActionDtos.SendRunInvitationRequest;
import com.virtualrun.platform.buddy.dto.BuddyActionDtos.UpdateGroupLocationRequest;
import com.virtualrun.platform.buddy.dto.BuddyProfileRequest;
import com.virtualrun.platform.buddy.dto.BuddyProfileResponse;
import com.virtualrun.platform.buddy.dto.BuddyRequestResponse;
import com.virtualrun.platform.buddy.dto.CreateGroupRunRequest;
import com.virtualrun.platform.buddy.dto.GroupRunResponse;
import com.virtualrun.platform.buddy.dto.ReportUserRequest;
import com.virtualrun.platform.buddy.dto.RunInvitationResponse;
import com.virtualrun.platform.buddy.dto.SendBuddyRequestDto;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Coordinates Run With Me Buddy discovery, requests, connections, blocking/reporting safety tools,
 * run invitations, group runs, and opt-in active group live location sharing.
 */
@Service
public class BuddyService {

    private final BuddyProfileRepository profileRepository;
    private final BuddyRequestRepository requestRepository;
    private final BuddyConnectionRepository connectionRepository;
    private final UserBlockRepository blockRepository;
    private final UserReportRepository reportRepository;
    private final GroupRunRepository groupRunRepository;
    private final GroupRunMemberRepository groupRunMemberRepository;
    private final RunInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    public BuddyService(
            BuddyProfileRepository profileRepository,
            BuddyRequestRepository requestRepository,
            BuddyConnectionRepository connectionRepository,
            UserBlockRepository blockRepository,
            UserReportRepository reportRepository,
            GroupRunRepository groupRunRepository,
            GroupRunMemberRepository groupRunMemberRepository,
            RunInvitationRepository invitationRepository,
            UserRepository userRepository,
            AuthService authService
    ) {
        this.profileRepository = profileRepository;
        this.requestRepository = requestRepository;
        this.connectionRepository = connectionRepository;
        this.blockRepository = blockRepository;
        this.reportRepository = reportRepository;
        this.groupRunRepository = groupRunRepository;
        this.groupRunMemberRepository = groupRunMemberRepository;
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public BuddyProfileResponse getMyProfile(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        return profileRepository.findByUserId(me.getId())
                .map(p -> BuddyProfileResponse.from(p, "SELF", null))
                .orElseGet(() -> new BuddyProfileResponse(
                        null,
                        me.getId(),
                        me.getFullName(),
                        null,
                        me.getCity(),
                        "5 km",
                        "5:30 - 6:30 /km",
                        new BigDecimal("5.30"),
                        new BigDecimal("6.30"),
                        "INTERMEDIATE",
                        "MORNING",
                        "Tue, Thu, Sat",
                        "",
                        false,
                        me.isRestricted(),
                        "SELF",
                        null,
                        null
                ));
    }

    @Transactional
    public BuddyProfileResponse upsertMyProfile(String userEmail, BuddyProfileRequest request) {
        User me = authService.getByEmailOrThrow(userEmail);
        if (request.minPaceMinKm().compareTo(request.maxPaceMinKm()) > 0) {
            throw new BadRequestException("Minimum pace cannot exceed maximum pace.");
        }

        BuddyProfile profile = profileRepository.findByUserId(me.getId()).orElseGet(() -> {
            BuddyProfile created = new BuddyProfile();
            created.setUser(me);
            return created;
        });

        profile.setDisplayName(request.displayName().trim());
        profile.setPhotoUrl(request.photoUrl() != null && !request.photoUrl().isBlank() ? request.photoUrl().trim() : null);
        profile.setCityArea(request.cityArea().trim());
        profile.setPreferredDistance(request.preferredDistance().trim());
        profile.setPaceRangeLabel(request.paceRangeLabel().trim());
        profile.setMinPaceMinKm(request.minPaceMinKm());
        profile.setMaxPaceMinKm(request.maxPaceMinKm());
        profile.setExperienceLevel(request.experienceLevel().trim().toUpperCase());
        profile.setPreferredTime(request.preferredTime().trim().toUpperCase());
        profile.setPreferredDays(request.preferredDays().trim());
        profile.setBio(request.bio() != null && !request.bio().isBlank() ? request.bio().trim() : null);
        profile.setVisible(request.visible());

        return BuddyProfileResponse.from(profileRepository.save(profile), "SELF", null);
    }

    @Transactional(readOnly = true)
    public List<BuddyProfileResponse> discoverBuddies(
            String userEmail,
            String distance,
            BigDecimal minPace,
            BigDecimal maxPace,
            String preferredTime,
            String preferredDay,
            String cityArea,
            String experienceLevel
    ) {
        User me = authService.getByEmailOrThrow(userEmail);
        Set<Long> blockedUserIds = getBlockedPeerIds(me.getId());
        Set<Long> connectedUserIds = getConnectedPeerIds(me.getId());
        Map<Long, BuddyRequest> pendingSent = new HashMap<>();
        Map<Long, BuddyRequest> pendingReceived = new HashMap<>();
        for (BuddyRequest r : requestRepository.findBySenderIdOrderByCreatedAtDesc(me.getId())) {
            if ("PENDING".equals(r.getStatus())) {
                pendingSent.put(r.getReceiver().getId(), r);
            }
        }
        for (BuddyRequest r : requestRepository.findByReceiverIdOrderByCreatedAtDesc(me.getId())) {
            if ("PENDING".equals(r.getStatus())) {
                pendingReceived.put(r.getSender().getId(), r);
            }
        }

        return profileRepository.findByVisibleTrueOrderByUpdatedAtDesc()
                .stream()
                .filter(p -> !p.getUser().getId().equals(me.getId()))
                .filter(p -> !p.getUser().isRestricted())
                .filter(p -> p.getUser().getRole() != Role.ADMIN)
                .filter(p -> !blockedUserIds.contains(p.getUser().getId()))
                .filter(p -> distance == null || distance.isBlank()
                        || p.getPreferredDistance().toLowerCase(Locale.ROOT).contains(distance.trim().toLowerCase(Locale.ROOT)))
                .filter(p -> preferredTime == null || preferredTime.isBlank()
                        || p.getPreferredTime().equalsIgnoreCase(preferredTime.trim()))
                .filter(p -> experienceLevel == null || experienceLevel.isBlank()
                        || p.getExperienceLevel().equalsIgnoreCase(experienceLevel.trim()))
                .filter(p -> preferredDay == null || preferredDay.isBlank()
                        || p.getPreferredDays().toLowerCase(Locale.ROOT).contains(preferredDay.trim().toLowerCase(Locale.ROOT)))
                .filter(p -> cityArea == null || cityArea.isBlank()
                        || p.getCityArea().toLowerCase(Locale.ROOT).contains(cityArea.trim().toLowerCase(Locale.ROOT)))
                .filter(p -> minPace == null || p.getMaxPaceMinKm().compareTo(minPace) >= 0)
                .filter(p -> maxPace == null || p.getMinPaceMinKm().compareTo(maxPace) <= 0)
                .map(p -> {
                    Long uid = p.getUser().getId();
                    if (connectedUserIds.contains(uid)) {
                        return BuddyProfileResponse.from(p, "CONNECTED", null);
                    }
                    if (pendingSent.containsKey(uid)) {
                        return BuddyProfileResponse.from(p, "PENDING_SENT", pendingSent.get(uid).getId());
                    }
                    if (pendingReceived.containsKey(uid)) {
                        return BuddyProfileResponse.from(p, "PENDING_RECEIVED", pendingReceived.get(uid).getId());
                    }
                    return BuddyProfileResponse.from(p, "NONE", null);
                })
                .toList();
    }

    @Transactional
    public BuddyRequestResponse sendBuddyRequest(String userEmail, SendBuddyRequestDto dto) {
        User sender = authService.getByEmailOrThrow(userEmail);
        if (sender.getId().equals(dto.receiverUserId())) {
            throw new BadRequestException("You cannot send a buddy request to yourself.");
        }
        User receiver = userRepository.findById(dto.receiverUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Runner not found with ID: " + dto.receiverUserId()));

        if (receiver.isRestricted()) {
            throw new BadRequestException("This runner account is unavailable.");
        }
        if (blockRepository.existsBlockBetween(sender.getId(), receiver.getId())) {
            throw new BadRequestException("Cannot connect with a blocked user.");
        }
        if (areConnected(sender.getId(), receiver.getId())) {
            throw new BadRequestException("You are already connected with this running buddy.");
        }
        if (requestRepository.findPendingBetween(sender.getId(), receiver.getId()).isPresent()) {
            throw new BadRequestException("A pending buddy request already exists between you and this runner.");
        }

        BuddyRequest req = new BuddyRequest();
        req.setSender(sender);
        req.setReceiver(receiver);
        req.setStatus("PENDING");
        req.setMessage(dto.message() != null && !dto.message().isBlank() ? dto.message().trim() : null);
        return BuddyRequestResponse.from(requestRepository.save(req));
    }

    @Transactional(readOnly = true)
    public List<BuddyRequestResponse> listIncomingRequests(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        return requestRepository.findByReceiverIdOrderByCreatedAtDesc(me.getId())
                .stream()
                .filter(r -> !r.getSender().isRestricted())
                .map(BuddyRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BuddyRequestResponse> listOutgoingRequests(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        return requestRepository.findBySenderIdOrderByCreatedAtDesc(me.getId())
                .stream()
                .map(BuddyRequestResponse::from)
                .toList();
    }

    @Transactional
    public BuddyRequestResponse respondToRequest(Long requestId, String userEmail, boolean accept) {
        User me = authService.getByEmailOrThrow(userEmail);
        BuddyRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Buddy request not found with ID: " + requestId));

        if (!req.getReceiver().getId().equals(me.getId())) {
            throw new AccessDeniedException("Only the recipient can accept or reject this buddy request.");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("This buddy request has already been processed.");
        }
        if (blockRepository.existsBlockBetween(req.getSender().getId(), me.getId())) {
            throw new BadRequestException("Cannot accept a request from a blocked account.");
        }

        req.setRespondedAt(LocalDateTime.now());
        if (accept) {
            req.setStatus("ACCEPTED");
            if (!areConnected(req.getSender().getId(), me.getId())) {
                createConnection(req.getSender(), me);
            }
        } else {
            req.setStatus("REJECTED");
        }
        return BuddyRequestResponse.from(requestRepository.save(req));
    }

    @Transactional
    public BuddyRequestResponse cancelOutgoingRequest(Long requestId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        BuddyRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Buddy request not found with ID: " + requestId));
        if (!req.getSender().getId().equals(me.getId())) {
            throw new AccessDeniedException("Only the sender can cancel a pending buddy request.");
        }
        if (!"PENDING".equals(req.getStatus())) {
            throw new BadRequestException("Only pending requests can be cancelled.");
        }
        req.setStatus("CANCELLED");
        req.setRespondedAt(LocalDateTime.now());
        return BuddyRequestResponse.from(requestRepository.save(req));
    }

    @Transactional(readOnly = true)
    public List<BuddyProfileResponse> listConnections(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        Set<Long> blockedIds = getBlockedPeerIds(me.getId());
        return connectionRepository.findAllForUser(me.getId())
                .stream()
                .map(c -> c.getUserA().getId().equals(me.getId()) ? c.getUserB() : c.getUserA())
                .filter(peer -> !peer.isRestricted() && !blockedIds.contains(peer.getId()))
                .map(peer -> profileRepository.findByUserId(peer.getId())
                        .map(p -> BuddyProfileResponse.from(p, "CONNECTED", null))
                        .orElseGet(() -> new BuddyProfileResponse(
                                null,
                                peer.getId(),
                                peer.getFullName(),
                                null,
                                peer.getCity(),
                                "5 km",
                                "Flexible",
                                new BigDecimal("5.30"),
                                new BigDecimal("6.30"),
                                "INTERMEDIATE",
                                "FLEXIBLE",
                                "Weekends",
                                null,
                                true,
                                peer.isRestricted(),
                                "CONNECTED",
                                null,
                                null
                        )))
                .toList();
    }

    @Transactional
    public void removeConnection(Long peerUserId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        long a = Math.min(me.getId(), peerUserId);
        long b = Math.max(me.getId(), peerUserId);
        BuddyConnection conn = connectionRepository.findPair(a, b)
                .orElseThrow(() -> new ResourceNotFoundException("Buddy connection not found."));
        connectionRepository.delete(conn);
    }

    @Transactional
    public void blockUser(Long targetUserId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        if (me.getId().equals(targetUserId)) {
            throw new BadRequestException("You cannot block yourself.");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + targetUserId));

        if (blockRepository.findByBlockerIdAndBlockedId(me.getId(), target.getId()).isEmpty()) {
            UserBlock block = new UserBlock();
            block.setBlocker(me);
            block.setBlocked(target);
            blockRepository.save(block);
        }

        long a = Math.min(me.getId(), targetUserId);
        long b = Math.max(me.getId(), targetUserId);
        connectionRepository.findPair(a, b).ifPresent(connectionRepository::delete);

        for (BuddyRequest pending : requestRepository.findAllPendingBetween(me.getId(), targetUserId)) {
            pending.setStatus("CANCELLED");
            pending.setRespondedAt(LocalDateTime.now());
            requestRepository.save(pending);
        }
    }

    @Transactional
    public void unblockUser(Long targetUserId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        blockRepository.findByBlockerIdAndBlockedId(me.getId(), targetUserId)
                .ifPresent(blockRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listMyBlocks(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        return blockRepository.findByBlockerIdOrderByCreatedAtDesc(me.getId())
                .stream()
                .map(b -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("userId", b.getBlocked().getId());
                    m.put("displayName", b.getBlocked().getFullName());
                    m.put("blockedAt", b.getCreatedAt());
                    return m;
                })
                .toList();
    }

    @Transactional
    public Map<String, Object> reportUser(String userEmail, ReportUserRequest request) {
        User reporter = authService.getByEmailOrThrow(userEmail);
        if (reporter.getId().equals(request.reportedUserId())) {
            throw new BadRequestException("You cannot report yourself.");
        }
        User reported = userRepository.findById(request.reportedUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.reportedUserId()));

        UserReport report = new UserReport();
        report.setReporter(reporter);
        report.setReportedUser(reported);
        report.setReason(request.reason().trim().toUpperCase());
        report.setDetails(request.details().trim());
        report.setStatus("OPEN");
        UserReport saved = reportRepository.save(report);

        return Map.of(
                "id", saved.getId(),
                "status", saved.getStatus(),
                "message", "Safety report submitted to StridePulse administrators."
        );
    }

    @Transactional
    public RunInvitationResponse sendRunInvitation(String userEmail, SendRunInvitationRequest request) {
        User sender = authService.getByEmailOrThrow(userEmail);
        if (sender.getId().equals(request.receiverUserId())) {
            throw new BadRequestException("You cannot send a run invitation to yourself.");
        }
        User receiver = userRepository.findById(request.receiverUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Runner not found with ID: " + request.receiverUserId()));

        if (receiver.isRestricted() || blockRepository.existsBlockBetween(sender.getId(), receiver.getId())) {
            throw new BadRequestException("This runner cannot receive invitations from you.");
        }
        if (!areConnected(sender.getId(), receiver.getId())) {
            throw new BadRequestException("Connect as running buddies before sending direct run invitations.");
        }

        GroupRun groupRun = null;
        if (request.groupRunId() != null) {
            groupRun = groupRunRepository.findById(request.groupRunId())
                    .orElseThrow(() -> new ResourceNotFoundException("Group run not found."));
            if (!groupRun.getCreator().getId().equals(sender.getId())
                    && groupRunMemberRepository.findByGroupRunIdAndUserId(groupRun.getId(), sender.getId()).isEmpty()) {
                throw new AccessDeniedException("Only members can invite buddies to this group run.");
            }
        }

        RunInvitation inv = new RunInvitation();
        inv.setSender(sender);
        inv.setReceiver(receiver);
        inv.setGroupRun(groupRun);
        inv.setRunTitle(request.runTitle().trim());
        inv.setRunDate(request.runDate());
        inv.setStartTime(request.startTime().trim());
        inv.setMeetingPoint(request.meetingPoint().trim());
        inv.setTargetDistance(request.targetDistance().trim());
        inv.setExpectedPace(request.expectedPace().trim());
        inv.setVisibility(request.visibility() != null ? request.visibility().trim().toUpperCase() : "PRIVATE");
        inv.setStatus("PENDING");
        return RunInvitationResponse.from(invitationRepository.save(inv));
    }

    @Transactional(readOnly = true)
    public List<RunInvitationResponse> listMyInvitations(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        List<RunInvitation> all = invitationRepository.findByReceiverIdOrderByCreatedAtDesc(me.getId());
        all.addAll(invitationRepository.findBySenderIdOrderByCreatedAtDesc(me.getId()));
        return all.stream()
                .distinct()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .map(RunInvitationResponse::from)
                .toList();
    }

    @Transactional
    public RunInvitationResponse respondToInvitation(Long invitationId, String userEmail, String action) {
        User me = authService.getByEmailOrThrow(userEmail);
        RunInvitation inv = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("Run invitation not found with ID: " + invitationId));

        String normalized = action.trim().toUpperCase();
        if ("CANCELLED".equals(normalized)) {
            if (!inv.getSender().getId().equals(me.getId())) {
                throw new AccessDeniedException("Only the invitation sender can cancel it.");
            }
        } else if ("ACCEPTED".equals(normalized) || "DECLINED".equals(normalized)) {
            if (!inv.getReceiver().getId().equals(me.getId())) {
                throw new AccessDeniedException("Only the invited buddy can respond.");
            }
        } else {
            throw new BadRequestException("Action must be ACCEPTED, DECLINED, or CANCELLED.");
        }

        if (!"PENDING".equals(inv.getStatus())) {
            throw new BadRequestException("Invitation has already been processed.");
        }

        inv.setStatus(normalized);
        inv.setRespondedAt(LocalDateTime.now());
        RunInvitation saved = invitationRepository.save(inv);

        if ("ACCEPTED".equals(normalized) && inv.getGroupRun() != null) {
            GroupRun group = inv.getGroupRun();
            if ("UPCOMING".equals(group.getStatus()) || "ACTIVE".equals(group.getStatus())) {
                if (groupRunMemberRepository.findByGroupRunIdAndUserId(group.getId(), me.getId()).isEmpty()
                        && groupRunMemberRepository.countByGroupRunId(group.getId()) < group.getMaxMembers()) {
                    GroupRunMember member = new GroupRunMember();
                    member.setGroupRun(group);
                    member.setUser(me);
                    member.setRole("MEMBER");
                    member.setLiveLocationConsent(false);
                    groupRunMemberRepository.save(member);
                }
            }
        }
        return RunInvitationResponse.from(saved);
    }

    @Transactional
    public GroupRunResponse createGroupRun(String userEmail, CreateGroupRunRequest request) {
        User creator = authService.getByEmailOrThrow(userEmail);
        GroupRun group = new GroupRun();
        group.setCreator(creator);
        group.setTitle(request.title().trim());
        group.setDescription(request.description() != null && !request.description().isBlank() ? request.description().trim() : null);
        group.setRunDate(request.runDate());
        group.setStartTime(request.startTime().trim());
        group.setMeetingPoint(request.meetingPoint().trim());
        group.setCityArea(request.cityArea().trim());
        group.setTargetDistance(request.targetDistance().trim());
        group.setExpectedPace(request.expectedPace().trim());
        group.setMaxMembers(request.maxMembers());
        group.setVisibility(request.visibility().trim().toUpperCase());
        group.setStatus("UPCOMING");
        group.setPlannedRouteSummary(request.plannedRouteSummary() != null && !request.plannedRouteSummary().isBlank()
                ? request.plannedRouteSummary().trim() : null);

        GroupRun saved = groupRunRepository.save(group);

        GroupRunMember organizer = new GroupRunMember();
        organizer.setGroupRun(saved);
        organizer.setUser(creator);
        organizer.setRole("ORGANIZER");
        organizer.setLiveLocationConsent(false);
        groupRunMemberRepository.save(organizer);

        List<GroupRunMember> members = groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(saved.getId());
        return GroupRunResponse.from(saved, members, creator.getId());
    }

    @Transactional(readOnly = true)
    public List<GroupRunResponse> listVisibleGroupRuns(String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        Set<Long> blockedIds = getBlockedPeerIds(me.getId());
        Set<Long> myGroupIds = new HashSet<>();
        for (GroupRunMember m : groupRunMemberRepository.findByUserId(me.getId())) {
            myGroupIds.add(m.getGroupRun().getId());
        }

        return groupRunRepository.findAllByOrderByRunDateAscCreatedAtDesc()
                .stream()
                .filter(g -> !blockedIds.contains(g.getCreator().getId()) && !g.getCreator().isRestricted())
                .filter(g -> ("PUBLIC".equals(g.getVisibility()) && !"CANCELLED".equals(g.getStatus()))
                        || g.getCreator().getId().equals(me.getId())
                        || myGroupIds.contains(g.getId()))
                .map(g -> GroupRunResponse.from(g, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(g.getId()), me.getId()))
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupRunResponse getGroupRunDetails(Long groupId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        GroupRun group = groupRunRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group run not found with ID: " + groupId));
        boolean isMember = groupRunMemberRepository.findByGroupRunIdAndUserId(groupId, me.getId()).isPresent();
        if ("PRIVATE".equals(group.getVisibility()) && !isMember && me.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("This private group run is restricted to invited members.");
        }
        return GroupRunResponse.from(group, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(groupId), me.getId());
    }

    @Transactional
    public GroupRunResponse joinGroupRun(Long groupId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        GroupRun group = groupRunRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group run not found with ID: " + groupId));

        if ("CANCELLED".equals(group.getStatus()) || "COMPLETED".equals(group.getStatus())) {
            throw new BadRequestException("This group run is no longer open for joining.");
        }
        if (blockRepository.existsBlockBetween(me.getId(), group.getCreator().getId())) {
            throw new BadRequestException("You cannot join this group run.");
        }
        if ("PRIVATE".equals(group.getVisibility())) {
            throw new BadRequestException("Private group runs require an accepted invitation to join.");
        }
        if (groupRunMemberRepository.findByGroupRunIdAndUserId(groupId, me.getId()).isPresent()) {
            return getGroupRunDetails(groupId, userEmail);
        }
        if (groupRunMemberRepository.countByGroupRunId(groupId) >= group.getMaxMembers()) {
            throw new BadRequestException("This group run has reached its maximum capacity.");
        }

        GroupRunMember member = new GroupRunMember();
        member.setGroupRun(group);
        member.setUser(me);
        member.setRole("MEMBER");
        member.setLiveLocationConsent(false);
        groupRunMemberRepository.save(member);

        return GroupRunResponse.from(group, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(groupId), me.getId());
    }

    @Transactional
    public GroupRunResponse leaveGroupRun(Long groupId, String userEmail) {
        User me = authService.getByEmailOrThrow(userEmail);
        GroupRun group = groupRunRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group run not found with ID: " + groupId));
        if (group.getCreator().getId().equals(me.getId())) {
            throw new BadRequestException("Group organizers cannot leave directly; cancel or complete the group run instead.");
        }
        GroupRunMember member = groupRunMemberRepository.findByGroupRunIdAndUserId(groupId, me.getId())
                .orElseThrow(() -> new BadRequestException("You are not a member of this group run."));
        groupRunMemberRepository.delete(member);
        return GroupRunResponse.from(group, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(groupId), me.getId());
    }

    @Transactional
    public GroupRunResponse updateGroupRunStatus(Long groupId, String userEmail, String newStatus) {
        User me = authService.getByEmailOrThrow(userEmail);
        GroupRun group = groupRunRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group run not found with ID: " + groupId));
        if (!group.getCreator().getId().equals(me.getId()) && me.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Only the group organizer or an administrator can update group status.");
        }
        group.setStatus(newStatus.trim().toUpperCase());
        GroupRun saved = groupRunRepository.save(group);
        List<GroupRunMember> members = groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(groupId);
        if (!"ACTIVE".equals(saved.getStatus())) {
            for (GroupRunMember member : members) {
                member.setLiveLocationConsent(false);
                member.setLastLat(null);
                member.setLastLng(null);
                member.setLastLocationAt(null);
                groupRunMemberRepository.save(member);
            }
        }
        return GroupRunResponse.from(saved, members, me.getId());
    }

    @Transactional
    public GroupRunResponse updateMemberLiveLocation(Long groupId, String userEmail, UpdateGroupLocationRequest request) {
        User me = authService.getByEmailOrThrow(userEmail);
        GroupRun group = groupRunRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group run not found with ID: " + groupId));
        GroupRunMember member = groupRunMemberRepository.findByGroupRunIdAndUserId(groupId, me.getId())
                .orElseThrow(() -> new AccessDeniedException("Join this group run before configuring live location sharing."));

        if (request.consentToShare()) {
            if (!"ACTIVE".equals(group.getStatus())) {
                throw new BadRequestException("Live buddy location sharing is only allowed while the group run is ACTIVE.");
            }
            member.setLiveLocationConsent(true);
            if (request.latitude() != null && request.longitude() != null) {
                member.setLastLat(request.latitude());
                member.setLastLng(request.longitude());
                member.setLastLocationAt(LocalDateTime.now());
            }
        } else {
            member.setLiveLocationConsent(false);
            member.setLastLat(null);
            member.setLastLng(null);
            member.setLastLocationAt(null);
        }
        groupRunMemberRepository.save(member);
        return GroupRunResponse.from(group, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(groupId), me.getId());
    }

    // ---- Admin Moderation ----

    @Transactional(readOnly = true)
    public List<AdminReportResponse> listAllReportsForAdmin() {
        return reportRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AdminReportResponse::from)
                .toList();
    }

    @Transactional
    public AdminReportResponse reviewReport(Long reportId, String adminEmail, AdminReportResponse.ReviewReportRequest req) {
        User admin = authService.getByEmailOrThrow(adminEmail);
        UserReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("User report not found with ID: " + reportId));

        report.setStatus(req.status().trim().toUpperCase());
        report.setAdminNote(req.adminNote() != null && !req.adminNote().isBlank() ? req.adminNote().trim() : null);
        report.setReviewedAt(LocalDateTime.now());
        report.setReviewedBy(admin);

        if (Boolean.TRUE.equals(req.restrictReportedUser()) && report.getReportedUser().getRole() != Role.ADMIN) {
            report.getReportedUser().setRestricted(true);
            userRepository.save(report.getReportedUser());
        }

        return AdminReportResponse.from(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public List<GroupRunResponse> listAllGroupsForAdmin(String adminEmail) {
        User admin = authService.getByEmailOrThrow(adminEmail);
        return groupRunRepository.findAllByOrderByRunDateAscCreatedAtDesc()
                .stream()
                .map(g -> GroupRunResponse.from(g, groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(g.getId()), admin.getId()))
                .toList();
    }

    @Transactional
    public GroupRunResponse adminCancelGroupRun(Long groupId, String adminEmail) {
        return updateGroupRunStatus(groupId, adminEmail, "CANCELLED");
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAllProfilesForAdmin() {
        return profileRepository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .map(p -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", p.getId());
                    m.put("userId", p.getUser().getId());
                    m.put("displayName", p.getDisplayName());
                    m.put("email", p.getUser().getEmail());
                    m.put("cityArea", p.getCityArea());
                    m.put("preferredDistance", p.getPreferredDistance());
                    m.put("paceRangeLabel", p.getPaceRangeLabel());
                    m.put("experienceLevel", p.getExperienceLevel());
                    m.put("visible", p.isVisible());
                    m.put("restricted", p.getUser().isRestricted());
                    m.put("reportCount", reportRepository.countByReportedUserId(p.getUser().getId()));
                    return m;
                })
                .toList();
    }

    private boolean areConnected(Long userId1, Long userId2) {
        long a = Math.min(userId1, userId2);
        long b = Math.max(userId1, userId2);
        return connectionRepository.findPair(a, b).isPresent();
    }

    private void createConnection(User u1, User u2) {
        BuddyConnection conn = new BuddyConnection();
        if (u1.getId() < u2.getId()) {
            conn.setUserA(u1);
            conn.setUserB(u2);
        } else {
            conn.setUserA(u2);
            conn.setUserB(u1);
        }
        connectionRepository.save(conn);
    }

    private Set<Long> getBlockedPeerIds(Long myId) {
        Set<Long> blocked = new HashSet<>();
        for (UserBlock b : blockRepository.findAllInvolving(myId)) {
            if (b.getBlocker().getId().equals(myId)) {
                blocked.add(b.getBlocked().getId());
            } else {
                blocked.add(b.getBlocker().getId());
            }
        }
        return blocked;
    }

    private Set<Long> getConnectedPeerIds(Long myId) {
        Set<Long> peers = new HashSet<>();
        for (BuddyConnection c : connectionRepository.findAllForUser(myId)) {
            peers.add(c.getUserA().getId().equals(myId) ? c.getUserB().getId() : c.getUserA().getId());
        }
        return peers;
    }
}
