package com.virtualrun.platform.buddy;

import com.virtualrun.platform.buddy.dto.AdminReportResponse;
import com.virtualrun.platform.buddy.dto.GroupRunResponse;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.gps.dto.AdminGpsRunResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBuddyController {

    private final BuddyService buddyService;
    private final GpsRunService gpsRunService;

    public AdminBuddyController(BuddyService buddyService, GpsRunService gpsRunService) {
        this.buddyService = buddyService;
        this.gpsRunService = gpsRunService;
    }

    @GetMapping("/gps-runs")
    public ResponseEntity<List<AdminGpsRunResponse>> listGpsRuns() {
        return ResponseEntity.ok(gpsRunService.listAllRunsForAdmin());
    }

    @GetMapping("/buddy/reports")
    public ResponseEntity<List<AdminReportResponse>> listReports() {
        return ResponseEntity.ok(buddyService.listAllReportsForAdmin());
    }

    @PatchMapping("/buddy/reports/{id}/review")
    public ResponseEntity<AdminReportResponse> reviewReport(
            @PathVariable Long id,
            @Valid @RequestBody AdminReportResponse.ReviewReportRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.reviewReport(id, authentication.getName(), request));
    }

    @GetMapping("/buddy/groups")
    public ResponseEntity<List<GroupRunResponse>> listGroups(Authentication authentication) {
        return ResponseEntity.ok(buddyService.listAllGroupsForAdmin(authentication.getName()));
    }

    @PatchMapping("/buddy/groups/{id}/cancel")
    public ResponseEntity<GroupRunResponse> cancelGroup(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(buddyService.adminCancelGroupRun(id, authentication.getName()));
    }

    @GetMapping("/buddy/profiles")
    public ResponseEntity<List<Map<String, Object>>> listProfiles() {
        return ResponseEntity.ok(buddyService.listAllProfilesForAdmin());
    }
}
