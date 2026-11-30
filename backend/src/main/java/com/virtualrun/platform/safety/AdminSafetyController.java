package com.virtualrun.platform.safety;

import com.virtualrun.platform.safety.dto.AdminEmergencyIncidentResponse;
import com.virtualrun.platform.safety.dto.EmergencyConfigurationRequest;
import com.virtualrun.platform.safety.dto.EmergencyConfigurationResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSafetyController {

    private final SafetyService safetyService;

    public AdminSafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    public record RestrictUserRequest(boolean restricted) {}

    @PutMapping("/safety/config")
    public ResponseEntity<EmergencyConfigurationResponse> updateConfig(
            @Valid @RequestBody EmergencyConfigurationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(safetyService.updateConfiguration(authentication.getName(), request));
    }

    @GetMapping("/safety/incidents")
    public ResponseEntity<List<AdminEmergencyIncidentResponse>> listSanitizedIncidents() {
        return ResponseEntity.ok(safetyService.listSanitizedIncidentsForAdmin());
    }

    @PatchMapping("/users/{id}/restrict")
    public ResponseEntity<Map<String, Object>> restrictUser(
            @PathVariable Long id,
            @RequestBody RestrictUserRequest request
    ) {
        safetyService.setUserRestrictedStatus(id, request.restricted());
        return ResponseEntity.ok(Map.of(
                "userId", id,
                "restricted", request.restricted(),
                "message", request.restricted() ? "Account restricted." : "Account unrestricted."
        ));
    }
}
