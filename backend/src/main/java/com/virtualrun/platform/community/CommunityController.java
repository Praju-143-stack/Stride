package com.virtualrun.platform.community;

import com.virtualrun.platform.community.dto.CategoryResponse;
import com.virtualrun.platform.community.dto.CommunityActivityResponse;
import com.virtualrun.platform.community.dto.ParticipantCommunitySummaryResponse;
import com.virtualrun.platform.community.dto.VolunteerRegistrationResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/community")
public class CommunityController {

    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        return ResponseEntity.ok(communityService.listCategories());
    }

    @GetMapping("/activities")
    public ResponseEntity<List<CommunityActivityResponse>> listActivities(
            @RequestParam(value = "categoryCode", required = false) String categoryCode,
            @RequestParam(value = "status", required = false) ActivityStatus status,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "location", required = false) String location,
            @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(value = "lat", required = false) Double lat,
            @RequestParam(value = "lng", required = false) Double lng
    ) {
        return ResponseEntity.ok(communityService.listActivities(
                categoryCode, status, search, location, fromDate, toDate, lat, lng
        ));
    }

    @GetMapping("/activities/{id}")
    public ResponseEntity<CommunityActivityResponse> getActivity(@PathVariable Long id) {
        return ResponseEntity.ok(communityService.getActivity(id));
    }

    @PostMapping("/activities/{id}/register")
    public ResponseEntity<VolunteerRegistrationResponse> registerForActivity(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(communityService.registerForActivity(id, authentication.getName()));
    }

    @PostMapping("/activities/{id}/cancel")
    public ResponseEntity<VolunteerRegistrationResponse> cancelRegistration(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(communityService.cancelRegistration(id, authentication.getName()));
    }

    @GetMapping("/registrations/my")
    public ResponseEntity<ParticipantCommunitySummaryResponse> myCommunitySummary(Authentication authentication) {
        return ResponseEntity.ok(communityService.getParticipantCommunitySummary(authentication.getName()));
    }
}
