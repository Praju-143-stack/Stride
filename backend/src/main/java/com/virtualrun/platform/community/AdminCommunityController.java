package com.virtualrun.platform.community;

import com.virtualrun.platform.community.dto.CommunityActivityResponse;
import com.virtualrun.platform.community.dto.RecordActivityImpactRequest;
import com.virtualrun.platform.community.dto.SaveCommunityActivityRequest;
import com.virtualrun.platform.community.dto.UpdateActivityStatusRequest;
import com.virtualrun.platform.community.dto.VerifyVolunteerRequest;
import com.virtualrun.platform.community.dto.VolunteerRegistrationResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/community")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCommunityController {

    private final CommunityService communityService;

    public AdminCommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @PostMapping("/activities")
    public ResponseEntity<CommunityActivityResponse> createActivity(
            @Valid @RequestBody SaveCommunityActivityRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.createActivity(request));
    }

    @PutMapping("/activities/{id}")
    public ResponseEntity<CommunityActivityResponse> updateActivity(
            @PathVariable Long id,
            @Valid @RequestBody SaveCommunityActivityRequest request
    ) {
        return ResponseEntity.ok(communityService.updateActivity(id, request));
    }

    @PostMapping(value = "/activities/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CommunityActivityResponse> uploadImage(
            @PathVariable Long id,
            @RequestParam("image") MultipartFile image
    ) {
        return ResponseEntity.ok(communityService.uploadActivityImage(id, image));
    }

    @PatchMapping("/activities/{id}/status")
    public ResponseEntity<CommunityActivityResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateActivityStatusRequest request
    ) {
        return ResponseEntity.ok(communityService.updateActivityStatus(id, request.status()));
    }

    @DeleteMapping("/activities/{id}")
    public ResponseEntity<Void> deleteActivity(@PathVariable Long id) {
        communityService.deleteActivity(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/activities/{id}/volunteers")
    public ResponseEntity<List<VolunteerRegistrationResponse>> listVolunteers(@PathVariable Long id) {
        return ResponseEntity.ok(communityService.listActivityVolunteers(id));
    }

    @PostMapping("/activities/{id}/impact")
    public ResponseEntity<CommunityActivityResponse> recordImpact(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody RecordActivityImpactRequest request
    ) {
        return ResponseEntity.ok(communityService.recordActivityImpact(id, authentication.getName(), request));
    }

    @PatchMapping("/registrations/{registrationId}/verify")
    public ResponseEntity<VolunteerRegistrationResponse> verifyVolunteer(
            @PathVariable Long registrationId,
            Authentication authentication,
            @Valid @RequestBody VerifyVolunteerRequest request
    ) {
        return ResponseEntity.ok(
                communityService.verifyVolunteerParticipation(registrationId, authentication.getName(), request)
        );
    }
}
