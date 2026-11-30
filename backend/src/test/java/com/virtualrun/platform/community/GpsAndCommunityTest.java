package com.virtualrun.platform.community;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.community.dto.RecordActivityImpactRequest;
import com.virtualrun.platform.community.dto.SaveCommunityActivityRequest;
import com.virtualrun.platform.community.dto.VerifyVolunteerRequest;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.gps.GpsRun;
import com.virtualrun.platform.gps.GpsRunRepository;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.gps.GpsRunStatus;
import com.virtualrun.platform.gps.dto.FinishGpsRunRequest;
import com.virtualrun.platform.gps.dto.GpsPointDto;
import com.virtualrun.platform.gps.dto.TrackGpsRunRequest;
import com.virtualrun.platform.gps.dto.UpdateGpsRunStatusRequest;
import com.virtualrun.platform.storage.ProofStorageService;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.RunSubmissionService;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GpsAndCommunityTest {

    @Mock private GpsRunRepository gpsRunRepository;
    @Mock private AuthService authService;
    @Mock private EventService eventService;
    @Mock private RunSubmissionService submissionService;
    @Mock private RunSubmissionRepository submissionRepository;

    @Mock private ActivityCategoryRepository categoryRepository;
    @Mock private CommunityActivityRepository activityRepository;
    @Mock private VolunteerRegistrationRepository registrationRepository;
    @Mock private ImpactRecordRepository impactRecordRepository;
    @Mock private ProofStorageService storageService;

    @Test
    void gpsServiceFiltersInvalidCoordsAndImpossibleJumpsAndProtectsOwnership() {
        User owner = buildUser(1L, "runner1@example.com", Role.PARTICIPANT);
        User other = buildUser(2L, "runner2@example.com", Role.PARTICIPANT);

        GpsRun run = new GpsRun();
        ReflectionTestUtils.setField(run, "id", 100L);
        run.setParticipant(owner);
        run.setStatus(GpsRunStatus.ACTIVE);
        run.setStartTime(LocalDateTime.now().minusMinutes(10));
        run.setRunDate(LocalDate.now());

        when(authService.getByEmailOrThrow("runner1@example.com")).thenReturn(owner);
        when(authService.getByEmailOrThrow("runner2@example.com")).thenReturn(other);
        when(gpsRunRepository.findById(100L)).thenReturn(Optional.of(run));
        when(gpsRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GpsRunService gpsService = new GpsRunService(
                gpsRunRepository, authService, eventService, submissionService, submissionRepository, new ObjectMapper()
        );

        long baseTs = 1_700_000_000_000L;
        // Point 1 & Point 2 (~1.11 km over 300s = ~13.3 km/h realistic), Point 3 invalid lat, Point 4 impossible 500km jump in 2s
        List<GpsPointDto> pts = List.of(
                new GpsPointDto(12.9716, 77.5946, baseTs, 10.0),
                new GpsPointDto(12.9816, 77.5946, baseTs + 300_000L, 12.0),
                new GpsPointDto(99.0, 77.5946, baseTs + 310_000L, 10.0),
                new GpsPointDto(17.0, 78.0, baseTs + 312_000L, 10.0)
        );

        var tracked = gpsService.appendTrackingUpdate(100L, "runner1@example.com",
                new TrackGpsRunRequest(pts, 300L, 1450, "DEVICE_MOTION"));
        assertTrue(tracked.distanceKm().doubleValue() > 1.0 && tracked.distanceKm().doubleValue() < 1.3);
        assertEquals(1450, tracked.estimatedSteps());

        // Pause & Resume preserve state
        var paused = gpsService.updateRunStatus(100L, "runner1@example.com",
                new UpdateGpsRunStatusRequest(GpsRunStatus.PAUSED, 305L, 1450, "DEVICE_MOTION"));
        assertEquals("PAUSED", paused.status());

        // Private GPS route access denied for other participant
        assertThrows(AccessDeniedException.class, () -> gpsService.getRunDetails(100L, "runner2@example.com"));

        // Finish saves final calories & pace
        var finished = gpsService.finishRun(100L, "runner1@example.com",
                new FinishGpsRunRequest(List.of(), 310L, 1460, "DEVICE_MOTION", null, null, null, null, false));
        assertEquals("FINISHED", finished.status());
        assertTrue(finished.estimatedCalories() > 50);
    }

    @Test
    void communityEnforcesCapacityDuplicatesCancellationAndAdminOnlyImpact() {
        User runner = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        User admin = buildUser(99L, "admin@example.com", Role.ADMIN);

        ActivityCategory cat = new ActivityCategory();
        ReflectionTestUtils.setField(cat, "id", 1L);
        cat.setCode("PLANTATION_DRIVES");
        cat.setName("Plantation Drives");

        CommunityActivity activity = new CommunityActivity();
        ReflectionTestUtils.setField(activity, "id", 5L);
        activity.setCategory(cat);
        activity.setTitle("Lake Park Plantation");
        activity.setDescription("Native sapling plantation.");
        activity.setActivityDate(LocalDate.now().plusDays(10));
        activity.setStartTime("07:00");
        activity.setLocation("Bengaluru");
        activity.setOrganizerName("Green Runners");
        activity.setOrganizerContact("green@stridepulse.local");
        activity.setMaxCapacity(1);
        activity.setStatus(ActivityStatus.OPEN);

        CommunityService service = new CommunityService(
                categoryRepository, activityRepository, registrationRepository,
                impactRecordRepository, authService, storageService
        );

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(runner);
        when(authService.getByEmailOrThrow("admin@example.com")).thenReturn(admin);
        when(activityRepository.findWithCategoryById(5L)).thenReturn(Optional.of(activity));

        // 1. Register succeeds with 0 pre-awarded trees
        when(registrationRepository.findByActivityIdAndParticipantId(5L, 1L)).thenReturn(Optional.empty());
        when(registrationRepository.countByActivityIdAndStatusIn(eq(5L), any())).thenReturn(0L);
        when(registrationRepository.save(any())).thenAnswer(inv -> {
            VolunteerRegistration r = inv.getArgument(0);
            ReflectionTestUtils.setField(r, "id", 11L);
            r.setRegisteredAt(LocalDateTime.now());
            return r;
        });

        var regResp = service.registerForActivity(5L, "runner@example.com");
        assertEquals("REGISTERED", regResp.status());
        assertEquals(0, regResp.verifiedTreesPlanted());
        assertFalse(regResp.verifiedCleanupCompleted());

        // 2. Duplicate registration blocked with ConflictException
        VolunteerRegistration existing = new VolunteerRegistration();
        ReflectionTestUtils.setField(existing, "id", 11L);
        existing.setActivity(activity);
        existing.setParticipant(runner);
        existing.setStatus(VolunteerRegistrationStatus.REGISTERED);
        existing.setRegisteredAt(LocalDateTime.now());
        when(registrationRepository.findByActivityIdAndParticipantId(5L, 1L)).thenReturn(Optional.of(existing));
        assertThrows(ConflictException.class, () -> service.registerForActivity(5L, "runner@example.com"));

        // 3. Capacity restriction blocks second runner
        User runner2 = buildUser(2L, "runner2@example.com", Role.PARTICIPANT);
        when(authService.getByEmailOrThrow("runner2@example.com")).thenReturn(runner2);
        when(registrationRepository.findByActivityIdAndParticipantId(5L, 2L)).thenReturn(Optional.empty());
        when(registrationRepository.countByActivityIdAndStatusIn(eq(5L), any())).thenReturn(1L);
        assertThrows(ConflictException.class, () -> service.registerForActivity(5L, "runner2@example.com"));

        // 4. Cancel succeeds before completion
        var cancelled = service.cancelRegistration(5L, "runner@example.com");
        assertEquals("CANCELLED", cancelled.status());

        // 5. Admin records impact & marks activity COMPLETED -> subsequent registration fails
        when(activityRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(impactRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var impactUpdated = service.recordActivityImpact(5L, "admin@example.com",
                new RecordActivityImpactRequest(45, new BigDecimal("18.50"), new BigDecimal("3.00"), "45 saplings", true));
        assertEquals("COMPLETED", impactUpdated.status());
        assertEquals(45, impactUpdated.totalTreesPlanted());
        assertThrows(BadRequestException.class, () -> service.registerForActivity(5L, "runner2@example.com"));

        // 6. Admin verifies volunteer trees & cleanup
        existing.setStatus(VolunteerRegistrationStatus.REGISTERED);
        when(registrationRepository.findById(11L)).thenReturn(Optional.of(existing));
        var verifiedVol = service.verifyVolunteerParticipation(11L, "admin@example.com",
                new VerifyVolunteerRequest(true, 4, true, "Great help"));
        assertEquals("ATTENDED", verifiedVol.status());
        assertEquals(4, verifiedVol.verifiedTreesPlanted());
        assertTrue(verifiedVol.verifiedCleanupCompleted());
    }

    private static User buildUser(Long id, String email, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setFullName("Test User");
        u.setEmail(email);
        u.setCity("Bengaluru");
        u.setPassword("hashed");
        u.setRole(role);
        return u;
    }
}
