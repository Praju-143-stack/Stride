package com.virtualrun.platform.safety;

import com.virtualrun.platform.safety.dto.EmergencyConfigurationResponse;
import com.virtualrun.platform.safety.dto.EmergencyContactRequest;
import com.virtualrun.platform.safety.dto.EmergencyContactResponse;
import com.virtualrun.platform.safety.dto.EmergencyIncidentResponse;
import com.virtualrun.platform.safety.dto.PublicSharedLocationResponse;
import com.virtualrun.platform.safety.dto.ShareEmergencyLocationRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/safety")
public class SafetyController {

    private final SafetyService safetyService;

    public SafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    @GetMapping("/config")
    public ResponseEntity<EmergencyConfigurationResponse> getConfiguration() {
        return ResponseEntity.ok(safetyService.getConfiguration());
    }

    @GetMapping("/contacts")
    public ResponseEntity<List<EmergencyContactResponse>> listMyContacts(Authentication authentication) {
        return ResponseEntity.ok(safetyService.listMyContacts(authentication.getName()));
    }

    @PostMapping("/contacts")
    public ResponseEntity<EmergencyContactResponse> addContact(
            @Valid @RequestBody EmergencyContactRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(safetyService.addContact(authentication.getName(), request));
    }

    @PutMapping("/contacts/{id}")
    public ResponseEntity<EmergencyContactResponse> updateContact(
            @PathVariable Long id,
            @Valid @RequestBody EmergencyContactRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(safetyService.updateContact(id, authentication.getName(), request));
    }

    @DeleteMapping("/contacts/{id}")
    public ResponseEntity<Map<String, String>> deleteContact(
            @PathVariable Long id,
            Authentication authentication
    ) {
        safetyService.deleteContact(id, authentication.getName());
        return ResponseEntity.ok(Map.of("message", "Emergency contact deleted."));
    }

    @PostMapping("/emergency")
    public ResponseEntity<EmergencyIncidentResponse> triggerAssistance(
            @Valid @RequestBody ShareEmergencyLocationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(safetyService.triggerAssistance(authentication.getName(), request));
    }

    @PostMapping("/emergency/{id}/stop-sharing")
    public ResponseEntity<EmergencyIncidentResponse> stopSharing(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(safetyService.stopLocationSharing(id, authentication.getName()));
    }

    @PostMapping("/emergency/{id}/resolve")
    public ResponseEntity<EmergencyIncidentResponse> resolveIncident(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(safetyService.resolveIncident(id, authentication.getName()));
    }

    @GetMapping("/emergency/my")
    public ResponseEntity<List<EmergencyIncidentResponse>> listMyIncidents(Authentication authentication) {
        return ResponseEntity.ok(safetyService.listMyIncidents(authentication.getName()));
    }

    @GetMapping("/share/{token}")
    public ResponseEntity<PublicSharedLocationResponse> getPublicSharedLocation(@PathVariable String token) {
        return ResponseEntity.ok(safetyService.getPublicSharedLocation(token));
    }
}
