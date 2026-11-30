package com.virtualrun.platform.user;

import com.virtualrun.platform.user.dto.AdminOverviewStatsResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stats")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminParticipantService adminService;

    public AdminDashboardController(AdminParticipantService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public ResponseEntity<AdminOverviewStatsResponse> getOverviewStats() {
        return ResponseEntity.ok(adminService.getOverviewStats());
    }
}
