package com.virtualrun.platform.submission;

import com.virtualrun.platform.submission.dto.RunSubmissionResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/runs")
public class RunSubmissionController {

    private final RunSubmissionService submissionService;

    public RunSubmissionController(RunSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RunSubmissionResponse> submitRun(
            Authentication authentication,
            @RequestParam("eventId") Long eventId,
            @RequestParam("category") String category,
            @RequestParam("distanceKm") BigDecimal distanceKm,
            @RequestParam("durationSeconds") Long durationSeconds,
            @RequestParam("runDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate runDate,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestParam(value = "proofScreenshot", required = false) MultipartFile proofScreenshot,
            @RequestParam(value = "startTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(value = "endTime", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(value = "estimatedSteps", required = false) Integer estimatedSteps,
            @RequestParam(value = "stepSource", required = false) String stepSource,
            @RequestParam(value = "estimatedCalories", required = false) Integer estimatedCalories,
            @RequestParam(value = "trackingSource", required = false) String trackingSource,
            @RequestParam(value = "gpsRouteJson", required = false) String gpsRouteJson
    ) {
        boolean isDefaultUpload = trackingSource == null || trackingSource.isBlank()
                || "SCREENSHOT_UPLOAD".equalsIgnoreCase(trackingSource.trim());
        RunSubmissionResponse created = (isDefaultUpload && startTime == null && endTime == null
                && estimatedSteps == null && estimatedCalories == null && gpsRouteJson == null)
                ? submissionService.submitRun(
                        authentication.getName(), eventId, category, distanceKm, durationSeconds, runDate, notes, proofScreenshot)
                : submissionService.submitRunWithTelemetry(
                        authentication.getName(), eventId, category, distanceKm, durationSeconds, runDate, notes,
                        proofScreenshot, startTime, endTime, estimatedSteps, stepSource, estimatedCalories,
                        trackingSource, gpsRouteJson);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/my")
    public ResponseEntity<List<RunSubmissionResponse>> listMyRuns(Authentication authentication) {
        return ResponseEntity.ok(submissionService.listParticipantSubmissions(authentication.getName()));
    }
}
