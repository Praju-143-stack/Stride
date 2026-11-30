package com.virtualrun.platform.gps;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.event.Event;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.gps.dto.AdminGpsRunResponse;
import com.virtualrun.platform.gps.dto.FinishGpsRunRequest;
import com.virtualrun.platform.gps.dto.GpsPointDto;
import com.virtualrun.platform.gps.dto.GpsRunResponse;
import com.virtualrun.platform.gps.dto.StartGpsRunRequest;
import com.virtualrun.platform.gps.dto.TrackGpsRunRequest;
import com.virtualrun.platform.gps.dto.UpdateGpsRunStatusRequest;
import com.virtualrun.platform.submission.RunFormatUtil;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.RunSubmissionService;
import com.virtualrun.platform.submission.dto.RunSubmissionResponse;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages live GPS run sessions, server-side Haversine calculation, jump filtering,
 * step/calorie telemetry, and optional integration with official run submissions.
 */
@Service
public class GpsRunService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double MAX_ACCEPTED_ACCURACY_M = 120.0;
    private static final double MAX_REALISTIC_SPEED_KMH = 45.0;
    private static final int MAX_STORED_POINTS = 5000;

    private final GpsRunRepository gpsRunRepository;
    private final AuthService authService;
    private final EventService eventService;
    private final RunSubmissionService submissionService;
    private final RunSubmissionRepository submissionRepository;
    private final ObjectMapper objectMapper;

    public GpsRunService(
            GpsRunRepository gpsRunRepository,
            AuthService authService,
            EventService eventService,
            RunSubmissionService submissionService,
            RunSubmissionRepository submissionRepository,
            ObjectMapper objectMapper
    ) {
        this.gpsRunRepository = gpsRunRepository;
        this.authService = authService;
        this.eventService = eventService;
        this.submissionService = submissionService;
        this.submissionRepository = submissionRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public GpsRunResponse startRun(String userEmail, StartGpsRunRequest request) {
        User participant = authService.getByEmailOrThrow(userEmail);
        GpsRun run = new GpsRun();
        run.setParticipant(participant);
        run.setStatus(GpsRunStatus.ACTIVE);
        run.setTrackingSource("GPS_TRACKER");
        run.setStepSource("UNAVAILABLE");

        if (request != null && request.eventId() != null) {
            Event event = eventService.findEntityById(request.eventId());
            run.setEvent(event);
        }
        if (request != null && request.category() != null && !request.category().isBlank()) {
            run.setCategory(request.category().trim());
        }

        GpsRun saved = gpsRunRepository.save(run);
        return GpsRunResponse.from(saved);
    }

    @Transactional
    public GpsRunResponse appendTrackingUpdate(Long runId, String userEmail, TrackGpsRunRequest request) {
        GpsRun run = findOwnedRunOrThrow(runId, userEmail);
        if (run.getStatus() == GpsRunStatus.FINISHED || run.getStatus() == GpsRunStatus.DISCARDED) {
            throw new BadRequestException("Cannot update GPS track on a finished or discarded run.");
        }

        List<GpsPointDto> merged = mergeAndFilterPoints(readPoints(run.getRoutePointsJson()), request != null ? request.points() : null);
        BigDecimal computedDistance = computeHaversineDistanceKm(merged);

        long duration = request != null && request.elapsedSeconds() != null
                ? Math.max(run.getTotalDurationSeconds(), request.elapsedSeconds())
                : run.getTotalDurationSeconds();

        run.setRoutePointsJson(writePoints(merged));
        run.setDistanceKm(computedDistance);
        run.setTotalDurationSeconds(duration);
        run.setAveragePace(RunFormatUtil.formatPace(computedDistance, duration));
        applyStepAndCalorieTelemetry(run, computedDistance,
                request != null ? request.estimatedSteps() : null,
                request != null ? request.stepSource() : null,
                null);

        return GpsRunResponse.from(gpsRunRepository.save(run));
    }

    @Transactional
    public GpsRunResponse updateRunStatus(Long runId, String userEmail, UpdateGpsRunStatusRequest request) {
        GpsRun run = findOwnedRunOrThrow(runId, userEmail);
        if (run.getStatus() == GpsRunStatus.FINISHED || run.getStatus() == GpsRunStatus.DISCARDED) {
            throw new BadRequestException("Finished or discarded runs cannot be paused or resumed.");
        }
        if (request.status() != GpsRunStatus.ACTIVE && request.status() != GpsRunStatus.PAUSED) {
            throw new BadRequestException("Status must be ACTIVE or PAUSED; use /finish to complete a run.");
        }

        run.setStatus(request.status());
        if (request.elapsedSeconds() != null) {
            run.setTotalDurationSeconds(Math.max(run.getTotalDurationSeconds(), request.elapsedSeconds()));
        }
        applyStepAndCalorieTelemetry(run, run.getDistanceKm(), request.estimatedSteps(), request.stepSource(), null);

        return GpsRunResponse.from(gpsRunRepository.save(run));
    }

    @Transactional
    public GpsRunResponse finishRun(Long runId, String userEmail, FinishGpsRunRequest request) {
        GpsRun run = findOwnedRunOrThrow(runId, userEmail);
        if (run.getStatus() == GpsRunStatus.FINISHED || run.getStatus() == GpsRunStatus.DISCARDED) {
            throw new BadRequestException("This GPS run has already been finished or discarded.");
        }

        List<GpsPointDto> merged = mergeAndFilterPoints(readPoints(run.getRoutePointsJson()), request.points());
        BigDecimal computedDistance = computeHaversineDistanceKm(merged);

        long duration = request.elapsedSeconds() != null
                ? Math.max(1L, Math.max(run.getTotalDurationSeconds(), request.elapsedSeconds()))
                : Math.max(1L, run.getTotalDurationSeconds());

        run.setStatus(GpsRunStatus.FINISHED);
        run.setEndTime(LocalDateTime.now());
        run.setRoutePointsJson(writePoints(merged));
        run.setDistanceKm(computedDistance);
        run.setTotalDurationSeconds(duration);
        run.setAveragePace(RunFormatUtil.formatPace(computedDistance, duration));
        applyStepAndCalorieTelemetry(
                run, computedDistance, request.estimatedSteps(), request.stepSource(), request.estimatedCalories()
        );

        if (request.eventId() != null) {
            Event event = eventService.findEntityById(request.eventId());
            run.setEvent(event);
        }
        if (request.category() != null && !request.category().isBlank()) {
            run.setCategory(request.category().trim());
        }

        GpsRun saved = gpsRunRepository.save(run);

        if (Boolean.TRUE.equals(request.submitToEvent())) {
            Long eventId = saved.getEvent() != null ? saved.getEvent().getId() : null;
            String category = saved.getCategory();
            if (eventId == null || category == null || category.isBlank()) {
                throw new BadRequestException("Select a registered event and distance category to submit this GPS run.");
            }
            if (merged.size() < 2) {
                throw new BadRequestException("At least 2 valid GPS points are required to submit a GPS-tracked run.");
            }
            RunSubmissionResponse created = submissionService.submitRunWithTelemetry(
                    userEmail,
                    eventId,
                    category,
                    saved.getDistanceKm(),
                    saved.getTotalDurationSeconds(),
                    saved.getRunDate(),
                    request.notes(),
                    null,
                    saved.getStartTime(),
                    saved.getEndTime(),
                    saved.getEstimatedSteps(),
                    saved.getStepSource(),
                    saved.getEstimatedCalories(),
                    "GPS_TRACKER",
                    saved.getRoutePointsJson()
            );
            saved.setSubmission(submissionRepository.getReferenceById(created.id()));
            saved = gpsRunRepository.save(saved);
        }

        return GpsRunResponse.from(saved);
    }

    @Transactional
    public GpsRunResponse discardRun(Long runId, String userEmail) {
        GpsRun run = findOwnedRunOrThrow(runId, userEmail);
        if (run.getSubmission() != null) {
            throw new BadRequestException("Submitted GPS runs cannot be discarded.");
        }
        if (run.getStatus() == GpsRunStatus.FINISHED) {
            throw new BadRequestException("Finished GPS runs cannot be discarded.");
        }
        run.setStatus(GpsRunStatus.DISCARDED);
        run.setEndTime(LocalDateTime.now());
        return GpsRunResponse.from(gpsRunRepository.save(run));
    }

    @Transactional
    public GpsRunResponse updateEmergencyStatus(Long runId, String userEmail, String emergencyStatus) {
        GpsRun run = findOwnedRunOrThrow(runId, userEmail);
        run.setEmergencyStatus(emergencyStatus);
        run.setEmergencyUpdatedAt(LocalDateTime.now());
        return GpsRunResponse.from(gpsRunRepository.save(run));
    }

    @Transactional(readOnly = true)
    public List<GpsRunResponse> listMyRuns(String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        return gpsRunRepository.findByParticipantIdOrderByCreatedAtDesc(participant.getId())
                .stream()
                .map(GpsRunResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminGpsRunResponse> listAllRunsForAdmin() {
        return gpsRunRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AdminGpsRunResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public GpsRunResponse getRunDetails(Long runId, String requesterEmail) {
        GpsRun run = findAccessibleRunOrThrow(runId, requesterEmail);
        return GpsRunResponse.from(run);
    }

    public BigDecimal computeHaversineDistanceKm(List<GpsPointDto> points) {
        if (points == null || points.size() < 2) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double totalKm = 0.0;
        for (int i = 1; i < points.size(); i++) {
            GpsPointDto prev = points.get(i - 1);
            GpsPointDto curr = points.get(i);
            totalKm += haversineKm(prev.lat(), prev.lng(), curr.lat(), curr.lng());
        }
        return BigDecimal.valueOf(totalKm).setScale(2, RoundingMode.HALF_UP);
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    private List<GpsPointDto> mergeAndFilterPoints(List<GpsPointDto> existing, List<GpsPointDto> incoming) {
        List<GpsPointDto> result = new ArrayList<>(existing);
        if (incoming == null || incoming.isEmpty()) {
            return result;
        }
        for (GpsPointDto pt : incoming) {
            if (result.size() >= MAX_STORED_POINTS) {
                break;
            }
            if (!isValidCoordinate(pt)) {
                continue;
            }
            if (!result.isEmpty()) {
                GpsPointDto prev = result.get(result.size() - 1);
                if (pt.ts() != null && prev.ts() != null && pt.ts() <= prev.ts()) {
                    continue;
                }
                double distKm = haversineKm(prev.lat(), prev.lng(), pt.lat(), pt.lng());
                if (pt.ts() != null && prev.ts() != null) {
                    double dtHours = Math.max(0.00027, (pt.ts() - prev.ts()) / 3_600_000.0);
                    double speedKmh = distKm / dtHours;
                    if (speedKmh > MAX_REALISTIC_SPEED_KMH) {
                        continue;
                    }
                } else if (distKm > 0.5) {
                    continue;
                }
            }
            result.add(pt);
        }
        return result;
    }

    private static boolean isValidCoordinate(GpsPointDto pt) {
        if (pt == null || pt.lat() == null || pt.lng() == null) {
            return false;
        }
        if (Double.isNaN(pt.lat()) || Double.isNaN(pt.lng())) {
            return false;
        }
        if (pt.lat() < -90.0 || pt.lat() > 90.0 || pt.lng() < -180.0 || pt.lng() > 180.0) {
            return false;
        }
        return pt.accuracy() == null || (pt.accuracy() >= 0.0 && pt.accuracy() <= MAX_ACCEPTED_ACCURACY_M);
    }

    private void applyStepAndCalorieTelemetry(
            GpsRun run,
            BigDecimal distanceKm,
            Integer estimatedSteps,
            String stepSource,
            Integer estimatedCalories
    ) {
        if (estimatedSteps != null && estimatedSteps >= 0) {
            run.setEstimatedSteps(Math.max(run.getEstimatedSteps(), estimatedSteps));
        }
        if (stepSource != null && !stepSource.isBlank()) {
            run.setStepSource(stepSource.trim().toUpperCase());
        }
        if (estimatedCalories != null && estimatedCalories >= 0) {
            run.setEstimatedCalories(estimatedCalories);
        } else {
            run.setEstimatedCalories((int) Math.round(distanceKm.doubleValue() * 62.0));
        }
    }

    private GpsRun findOwnedRunOrThrow(Long runId, String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        GpsRun run = gpsRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("GPS run not found with ID: " + runId));
        if (!run.getParticipant().getId().equals(participant.getId())) {
            throw new AccessDeniedException("You cannot modify another participant's GPS run.");
        }
        return run;
    }

    private GpsRun findAccessibleRunOrThrow(Long runId, String requesterEmail) {
        User requester = authService.getByEmailOrThrow(requesterEmail);
        GpsRun run = gpsRunRepository.findById(runId)
                .orElseThrow(() -> new ResourceNotFoundException("GPS run not found with ID: " + runId));
        boolean isOwner = run.getParticipant().getId().equals(requester.getId());
        boolean isAdmin = requester.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Private GPS route data is restricted to the run owner or an administrator.");
        }
        return run;
    }

    private List<GpsPointDto> readPoints(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private String writePoints(List<GpsPointDto> points) {
        if (points == null || points.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(points);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize GPS route points.", ex);
        }
    }
}
