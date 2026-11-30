package com.virtualrun.platform.gps;

import com.virtualrun.platform.gps.dto.FinishGpsRunRequest;
import com.virtualrun.platform.gps.dto.GpsRunResponse;
import com.virtualrun.platform.gps.dto.StartGpsRunRequest;
import com.virtualrun.platform.gps.dto.TrackGpsRunRequest;
import com.virtualrun.platform.gps.dto.UpdateEmergencyStatusRequest;
import com.virtualrun.platform.gps.dto.UpdateGpsRunStatusRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gps-runs")
public class GpsRunController {

    private final GpsRunService gpsRunService;

    public GpsRunController(GpsRunService gpsRunService) {
        this.gpsRunService = gpsRunService;
    }

    @PostMapping("/start")
    public ResponseEntity<GpsRunResponse> startRun(
            Authentication authentication,
            @Valid @RequestBody(required = false) StartGpsRunRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gpsRunService.startRun(authentication.getName(), request));
    }

    @PutMapping("/{id}/track")
    public ResponseEntity<GpsRunResponse> appendTracking(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody TrackGpsRunRequest request
    ) {
        return ResponseEntity.ok(gpsRunService.appendTrackingUpdate(id, authentication.getName(), request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<GpsRunResponse> updateStatus(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody UpdateGpsRunStatusRequest request
    ) {
        return ResponseEntity.ok(gpsRunService.updateRunStatus(id, authentication.getName(), request));
    }

    @PostMapping("/{id}/finish")
    public ResponseEntity<GpsRunResponse> finishRun(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody FinishGpsRunRequest request
    ) {
        return ResponseEntity.ok(gpsRunService.finishRun(id, authentication.getName(), request));
    }

    @PostMapping("/{id}/discard")
    public ResponseEntity<GpsRunResponse> discardRun(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(gpsRunService.discardRun(id, authentication.getName()));
    }

    @PatchMapping("/{id}/emergency-status")
    public ResponseEntity<GpsRunResponse> updateEmergencyStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmergencyStatusRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(gpsRunService.updateEmergencyStatus(id, authentication.getName(), request.emergencyStatus()));
    }

    @GetMapping("/my")
    public ResponseEntity<List<GpsRunResponse>> listMyRuns(Authentication authentication) {
        return ResponseEntity.ok(gpsRunService.listMyRuns(authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GpsRunResponse> getRunDetails(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(gpsRunService.getRunDetails(id, authentication.getName()));
    }
}
