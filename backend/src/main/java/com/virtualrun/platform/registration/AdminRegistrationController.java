package com.virtualrun.platform.registration;

import com.virtualrun.platform.registration.dto.AdminRegistrationResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/registrations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRegistrationController {

    private final RegistrationService registrationService;

    public AdminRegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping
    public ResponseEntity<List<AdminRegistrationResponse>> listRegistrations(
            @RequestParam(value = "eventId", required = false) Long eventId
    ) {
        return ResponseEntity.ok(registrationService.listAdminRegistrations(eventId));
    }
}
