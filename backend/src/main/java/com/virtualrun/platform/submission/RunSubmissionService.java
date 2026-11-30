package com.virtualrun.platform.submission;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.certificate.Certificate;
import com.virtualrun.platform.certificate.CertificateRepository;
import com.virtualrun.platform.certificate.CertificateService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.event.Event;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.event.EventStatus;
import com.virtualrun.platform.registration.EventRegistration;
import com.virtualrun.platform.registration.EventRegistrationRepository;
import com.virtualrun.platform.storage.ProofStorageService;
import com.virtualrun.platform.submission.dto.AdminSubmissionResponse;
import com.virtualrun.platform.submission.dto.ReviewSubmissionRequest;
import com.virtualrun.platform.submission.dto.RunSubmissionResponse;
import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RunSubmissionService {

    private static final Pattern DISTANCE_KM_PATTERN = Pattern.compile("^(\\d+(?:\\.\\d+)?)\\s*K$", Pattern.CASE_INSENSITIVE);

    private final RunSubmissionRepository submissionRepository;
    private final EventRegistrationRepository registrationRepository;
    private final CertificateRepository certificateRepository;
    private final AuthService authService;
    private final EventService eventService;
    private final ProofStorageService storageService;
    private final CertificateService certificateService;

    public RunSubmissionService(
            RunSubmissionRepository submissionRepository,
            EventRegistrationRepository registrationRepository,
            CertificateRepository certificateRepository,
            AuthService authService,
            EventService eventService,
            ProofStorageService storageService,
            CertificateService certificateService
    ) {
        this.submissionRepository = submissionRepository;
        this.registrationRepository = registrationRepository;
        this.certificateRepository = certificateRepository;
        this.authService = authService;
        this.eventService = eventService;
        this.storageService = storageService;
        this.certificateService = certificateService;
    }

    @Transactional
    public RunSubmissionResponse submitRun(
            String userEmail,
            Long eventId,
            String category,
            BigDecimal distanceKm,
            Long durationSeconds,
            LocalDate runDate,
            String notes,
            MultipartFile proofScreenshot
    ) {
        return submitRunWithTelemetry(
                userEmail, eventId, category, distanceKm, durationSeconds, runDate, notes, proofScreenshot,
                null, null, null, null, null, "SCREENSHOT_UPLOAD", null
        );
    }

    @Transactional
    public RunSubmissionResponse submitRunWithTelemetry(
            String userEmail,
            Long eventId,
            String category,
            BigDecimal distanceKm,
            Long durationSeconds,
            LocalDate runDate,
            String notes,
            MultipartFile proofScreenshot,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer estimatedSteps,
            String stepSource,
            Integer estimatedCalories,
            String trackingSource,
            String gpsRouteJson
    ) {
        User participant = authService.getByEmailOrThrow(userEmail);
        Event event = eventService.findEntityById(eventId);

        if (event.getStatus() == EventStatus.CLOSED) {
            throw new BadRequestException("Cannot submit runs for a closed event.");
        }
        EventRegistration registration = registrationRepository
                .findByParticipantIdAndEventId(participant.getId(), event.getId())
                .orElseThrow(() -> new BadRequestException("You must register for this event before submitting a run."));

        if (category == null || !event.getDistanceList().contains(category.trim())) {
            throw new BadRequestException("Invalid distance category for the selected event.");
        }
        String normalizedCategory = category.trim();
        if (!normalizedCategory.equals(registration.getSelectedDistance())) {
            throw new BadRequestException(
                    "Submitted category (" + normalizedCategory + ") must match your registered distance ("
                            + registration.getSelectedDistance() + ")."
            );
        }
        if (submissionRepository.existsByParticipantIdAndEventIdAndCategoryAndVerificationStatusIn(
                participant.getId(),
                event.getId(),
                normalizedCategory,
                List.of(VerificationStatus.PENDING, VerificationStatus.APPROVED)
        )) {
            throw new ConflictException(
                    "You already have a pending or approved submission for this event and distance category."
            );
        }
        if (distanceKm == null || distanceKm.compareTo(new BigDecimal("0.50")) < 0
                || distanceKm.compareTo(new BigDecimal("250.00")) > 0) {
            throw new BadRequestException("Distance must be between 0.50 km and 250.00 km.");
        }
        BigDecimal minimumCategoryDistance = extractMinimumDistanceKm(normalizedCategory);
        if (minimumCategoryDistance != null && distanceKm.compareTo(minimumCategoryDistance) < 0) {
            throw new BadRequestException(
                    "Logged distance (" + distanceKm + " km) is below the " + normalizedCategory + " minimum."
            );
        }
        if (durationSeconds == null || durationSeconds <= 0) {
            throw new BadRequestException("Duration must be greater than zero seconds.");
        }
        if (runDate == null || runDate.isAfter(LocalDate.now())) {
            throw new BadRequestException("Run date cannot be in the future.");
        }
        if (runDate.isBefore(event.getStartDate()) || runDate.isAfter(event.getEndDate())) {
            throw new BadRequestException(
                    "Run date must fall within the event window (" + event.getStartDate() + " to " + event.getEndDate() + ")."
            );
        }

        String normalizedSource = (trackingSource != null && !trackingSource.isBlank())
                ? trackingSource.trim().toUpperCase()
                : "SCREENSHOT_UPLOAD";

        String storedFilename = null;
        if (proofScreenshot != null && !proofScreenshot.isEmpty()) {
            storedFilename = storageService.storeProofImage(proofScreenshot);
        } else if (!"GPS_TRACKER".equals(normalizedSource)) {
            throw new BadRequestException("Proof screenshot file is required.");
        }

        if (estimatedSteps != null && estimatedSteps < 0) {
            throw new BadRequestException("Estimated steps cannot be negative.");
        }
        if (estimatedCalories != null && estimatedCalories < 0) {
            throw new BadRequestException("Estimated calories cannot be negative.");
        }

        RunSubmission submission = new RunSubmission();
        submission.setParticipant(participant);
        submission.setEvent(event);
        submission.setCategory(normalizedCategory);
        submission.setDistance(distanceKm);
        submission.setDurationSeconds(durationSeconds);
        submission.setRunningDate(runDate);
        submission.setNotes(notes != null && !notes.isBlank() ? notes.trim() : null);
        submission.setProofImagePath(storedFilename);
        submission.setVerificationStatus(VerificationStatus.PENDING);
        submission.setStartTime(startTime);
        submission.setEndTime(endTime);
        submission.setAveragePace(RunFormatUtil.formatPace(distanceKm, durationSeconds));
        submission.setEstimatedSteps(estimatedSteps);
        submission.setStepSource(stepSource);
        submission.setEstimatedCalories(estimatedCalories);
        submission.setTrackingSource(normalizedSource);
        submission.setGpsRouteJson(gpsRouteJson);

        RunSubmission saved = submissionRepository.save(submission);
        return RunSubmissionResponse.from(saved, null);
    }

    @Transactional(readOnly = true)
    public List<RunSubmissionResponse> listParticipantSubmissions(String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        Map<Long, String> certCodeBySubmissionId = new HashMap<>();
        for (Certificate cert : certificateRepository.findByParticipantIdOrderByIssueDateDesc(participant.getId())) {
            certCodeBySubmissionId.put(cert.getSubmission().getId(), cert.getCertificateNumber());
        }
        return submissionRepository.findByParticipantIdOrderBySubmittedAtDesc(participant.getId())
                .stream()
                .map(submission -> RunSubmissionResponse.from(
                        submission,
                        certCodeBySubmissionId.get(submission.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminSubmissionResponse> listAdminSubmissions(VerificationStatus status) {
        List<RunSubmission> items = status == null
                ? submissionRepository.findAllByOrderBySubmittedAtDesc()
                : submissionRepository.findByVerificationStatusOrderBySubmittedAtDesc(status);

        return items.stream()
                .map(AdminSubmissionResponse::from)
                .toList();
    }

    @Transactional
    public AdminSubmissionResponse reviewSubmission(
            Long submissionId,
            String adminEmail,
            ReviewSubmissionRequest request
    ) {
        if (request.decision() != VerificationStatus.APPROVED && request.decision() != VerificationStatus.REJECTED) {
            throw new BadRequestException("Review decision must be APPROVED or REJECTED.");
        }

        String trimmedNote = request.note() != null ? request.note().trim() : "";
        if (request.decision() == VerificationStatus.REJECTED && trimmedNote.length() < 5) {
            throw new BadRequestException("A rejection reason of at least 5 characters is required.");
        }

        RunSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Run submission not found with ID: " + submissionId));

        User admin = authService.getByEmailOrThrow(adminEmail);

        submission.setVerificationStatus(request.decision());
        submission.setReviewNote(trimmedNote.isEmpty() ? null : trimmedNote);
        submission.setReviewedBy(admin);
        submission.setReviewedAt(LocalDateTime.now());

        RunSubmission saved = submissionRepository.save(submission);
        if (saved.getVerificationStatus() == VerificationStatus.APPROVED) {
            certificateService.issueForApprovedSubmission(saved);
        } else {
            certificateRepository.findBySubmissionId(saved.getId())
                    .ifPresent(certificateRepository::delete);
        }

        return AdminSubmissionResponse.from(saved);
    }

    private BigDecimal extractMinimumDistanceKm(String category) {
        Matcher matcher = DISTANCE_KM_PATTERN.matcher(category);
        if (matcher.matches()) {
            return new BigDecimal(matcher.group(1));
        }
        return null;
    }
}
