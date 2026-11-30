package com.virtualrun.platform.user;

import com.virtualrun.platform.user.dto.AdminParticipantResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/participants")
@PreAuthorize("hasRole('ADMIN')")
public class AdminParticipantController {

    private final AdminParticipantService participantService;

    public AdminParticipantController(AdminParticipantService participantService) {
        this.participantService = participantService;
    }

    @GetMapping
    public ResponseEntity<List<AdminParticipantResponse>> listParticipants() {
        return ResponseEntity.ok(participantService.listParticipants());
    }
}
