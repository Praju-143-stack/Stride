package com.virtualrun.platform.buddy;

import com.virtualrun.platform.buddy.dto.BuddyActionDtos.SendRunInvitationRequest;
import com.virtualrun.platform.buddy.dto.BuddyActionDtos.UpdateGroupLocationRequest;
import com.virtualrun.platform.buddy.dto.BuddyActionDtos.UpdateGroupStatusRequest;
import com.virtualrun.platform.buddy.dto.BuddyProfileRequest;
import com.virtualrun.platform.buddy.dto.BuddyProfileResponse;
import com.virtualrun.platform.buddy.dto.BuddyRequestResponse;
import com.virtualrun.platform.buddy.dto.CreateGroupRunRequest;
import com.virtualrun.platform.buddy.dto.GroupRunResponse;
import com.virtualrun.platform.buddy.dto.ReportUserRequest;
import com.virtualrun.platform.buddy.dto.RunInvitationResponse;
import com.virtualrun.platform.buddy.dto.SendBuddyRequestDto;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/buddy")
public class BuddyController {

    private final BuddyService buddyService;

    public BuddyController(BuddyService buddyService) {
        this.buddyService = buddyService;
    }

    @GetMapping("/profile/me")
    public ResponseEntity<BuddyProfileResponse> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(buddyService.getMyProfile(authentication.getName()));
    }

    @PutMapping("/profile/me")
    public ResponseEntity<BuddyProfileResponse> upsertMyProfile(
            @Valid @RequestBody BuddyProfileRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.upsertMyProfile(authentication.getName(), request));
    }

    @GetMapping("/discover")
    public ResponseEntity<List<BuddyProfileResponse>> discover(
            @RequestParam(required = false) String distance,
            @RequestParam(required = false) BigDecimal minPace,
            @RequestParam(required = false) BigDecimal maxPace,
            @RequestParam(required = false) String preferredTime,
            @RequestParam(required = false) String preferredDay,
            @RequestParam(required = false) String cityArea,
            @RequestParam(required = false) String experienceLevel,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.discoverBuddies(
                authentication.getName(),
                distance,
                minPace,
                maxPace,
                preferredTime,
                preferredDay,
                cityArea,
                experienceLevel
        ));
    }

    @PostMapping("/requests")
    public ResponseEntity<BuddyRequestResponse> sendRequest(
            @Valid @RequestBody SendBuddyRequestDto request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buddyService.sendBuddyRequest(authentication.getName(), request));
    }

    @GetMapping("/requests/incoming")
    public ResponseEntity<List<BuddyRequestResponse>> listIncoming(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listIncomingRequests(authentication.getName()));
    }

    @GetMapping("/requests/outgoing")
    public ResponseEntity<List<BuddyRequestResponse>> listOutgoing(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listOutgoingRequests(authentication.getName()));
    }

    @PostMapping("/requests/{id}/accept")
    public ResponseEntity<BuddyRequestResponse> acceptRequest(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.respondToRequest(id, authentication.getName(), true));
    }

    @PostMapping("/requests/{id}/reject")
    public ResponseEntity<BuddyRequestResponse> rejectRequest(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.respondToRequest(id, authentication.getName(), false));
    }

    @PostMapping("/requests/{id}/cancel")
    public ResponseEntity<BuddyRequestResponse> cancelRequest(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.cancelOutgoingRequest(id, authentication.getName()));
    }

    @GetMapping("/connections")
    public ResponseEntity<List<BuddyProfileResponse>> listConnections(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listConnections(authentication.getName()));
    }

    @DeleteMapping("/connections/{peerUserId}")
    public ResponseEntity<Map<String, String>> removeConnection(
            @PathVariable Long peerUserId,
            Authentication authentication
    ) {
        buddyService.removeConnection(peerUserId, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Buddy connection removed."));
    }

    @PostMapping("/block/{targetUserId}")
    public ResponseEntity<Map<String, String>> blockUser(
            @PathVariable Long targetUserId,
            Authentication authentication
    ) {
        buddyService.blockUser(targetUserId, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Runner blocked successfully."));
    }

    @DeleteMapping("/block/{targetUserId}")
    public ResponseEntity<Map<String, String>> unblockUser(
            @PathVariable Long targetUserId,
            Authentication authentication
    ) {
        buddyService.unblockUser(targetUserId, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Runner unblocked."));
    }

    @GetMapping("/blocks")
    public ResponseEntity<List<Map<String, Object>>> listBlocks(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listMyBlocks(authentication.getName()));
    }

    @PostMapping("/reports")
    public ResponseEntity<Map<String, Object>> reportUser(
            @Valid @RequestBody ReportUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buddyService.reportUser(authentication.getName(), request));
    }

    @PostMapping("/invitations")
    public ResponseEntity<RunInvitationResponse> sendInvitation(
            @Valid @RequestBody SendRunInvitationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buddyService.sendRunInvitation(authentication.getName(), request));
    }

    @GetMapping("/invitations")
    public ResponseEntity<List<RunInvitationResponse>> listInvitations(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listMyInvitations(authentication.getName()));
    }

    @PostMapping("/invitations/{id}/accept")
    public ResponseEntity<RunInvitationResponse> acceptInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.respondToInvitation(id, authentication.getName(), "ACCEPTED"));
    }

    @PostMapping("/invitations/{id}/decline")
    public ResponseEntity<RunInvitationResponse> declineInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.respondToInvitation(id, authentication.getName(), "DECLINED"));
    }

    @PostMapping("/invitations/{id}/cancel")
    public ResponseEntity<RunInvitationResponse> cancelInvitation(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.respondToInvitation(id, authentication.getName(), "CANCELLED"));
    }

    @PostMapping("/groups")
    public ResponseEntity<GroupRunResponse> createGroupRun(
            @Valid @RequestBody CreateGroupRunRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(buddyService.createGroupRun(authentication.getName(), request));
    }

    @GetMapping("/groups")
    public ResponseEntity<List<GroupRunResponse>> listGroups(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listVisibleGroupRuns(authentication.getName()));
    }

    @GetMapping("/groups/{id}")
    public ResponseEntity<GroupRunResponse> getGroup(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.getGroupRunDetails(id, authentication.getName()));
    }

    @PostMapping("/groups/{id}/join")
    public ResponseEntity<GroupRunResponse> joinGroup(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.joinGroupRun(id, authentication.getName()));
    }

    @PostMapping("/groups/{id}/leave")
    public ResponseEntity<GroupRunResponse> leaveGroup(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.leaveGroupRun(id, authentication.getName()));
    }

    @PatchMapping("/groups/{id}/status")
    public ResponseEntity<GroupRunResponse> updateGroupStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGroupStatusRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.updateGroupRunStatus(id, authentication.getName(), request.status()));
    }

    @PutMapping("/groups/{id}/location")
    public ResponseEntity<GroupRunResponse> updateLiveLocation(
            @PathVariable Long id,
            @Valid @RequestBody UpdateGroupLocationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.updateMemberLiveLocation(id, authentication.getName(), request));
    }
}
