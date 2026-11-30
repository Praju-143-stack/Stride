package com.virtualrun.platform.registration;

import com.virtualrun.platform.registration.dto.CreateRegistrationRequest;
import com.virtualrun.platform.registration.dto.RegistrationResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(
            Authentication authentication,
            @Valid @RequestBody CreateRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.registerForEvent(authentication.getName(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<RegistrationResponse>> listMyRegistrations(Authentication authentication) {
        return ResponseEntity.ok(registrationService.listParticipantRegistrations(authentication.getName()));
    }
}
