package com.virtualrun.platform.submission;

import com.virtualrun.platform.submission.dto.AdminSubmissionResponse;
import com.virtualrun.platform.submission.dto.ReviewSubmissionRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/submissions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSubmissionController {

    private final RunSubmissionService submissionService;

    public AdminSubmissionController(RunSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping
    public ResponseEntity<List<AdminSubmissionResponse>> listSubmissions(
            @RequestParam(value = "status", required = false) VerificationStatus status
    ) {
        return ResponseEntity.ok(submissionService.listAdminSubmissions(status));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AdminSubmissionResponse> reviewSubmission(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody ReviewSubmissionRequest request
    ) {
        return ResponseEntity.ok(
                submissionService.reviewSubmission(id, authentication.getName(), request)
        );
    }
}
