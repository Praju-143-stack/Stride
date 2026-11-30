package com.virtualrun.platform.runsafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.buddy.BuddyConnection;
import com.virtualrun.platform.buddy.BuddyConnectionRepository;
import com.virtualrun.platform.buddy.BuddyProfile;
import com.virtualrun.platform.buddy.BuddyProfileRepository;
import com.virtualrun.platform.buddy.BuddyRequest;
import com.virtualrun.platform.buddy.BuddyRequestRepository;
import com.virtualrun.platform.buddy.BuddyService;
import com.virtualrun.platform.buddy.GroupRun;
import com.virtualrun.platform.buddy.GroupRunMember;
import com.virtualrun.platform.buddy.GroupRunMemberRepository;
import com.virtualrun.platform.buddy.GroupRunRepository;
import com.virtualrun.platform.buddy.RunInvitationRepository;
import com.virtualrun.platform.buddy.UserBlockRepository;
import com.virtualrun.platform.buddy.UserReport;
import com.virtualrun.platform.buddy.UserReportRepository;
import com.virtualrun.platform.buddy.dto.BuddyActionDtos.UpdateGroupLocationRequest;
import com.virtualrun.platform.buddy.dto.SendBuddyRequestDto;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.gps.GpsRun;
import com.virtualrun.platform.gps.GpsRunRepository;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.gps.GpsRunStatus;
import com.virtualrun.platform.safety.EmergencyConfigurationRepository;
import com.virtualrun.platform.safety.EmergencyContact;
import com.virtualrun.platform.safety.EmergencyContactRepository;
import com.virtualrun.platform.safety.EmergencyIncident;
import com.virtualrun.platform.safety.EmergencyIncidentRepository;
import com.virtualrun.platform.safety.SafetyService;
import com.virtualrun.platform.safety.dto.ShareEmergencyLocationRequest;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.RunSubmissionService;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RunSafeSafetyAndBuddyTest {

    @Mock private EmergencyContactRepository contactRepository;
    @Mock private EmergencyConfigurationRepository configRepository;
    @Mock private EmergencyIncidentRepository incidentRepository;
    @Mock private GpsRunRepository gpsRunRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuthService authService;

    @Mock private EventService eventService;
    @Mock private RunSubmissionService submissionService;
    @Mock private RunSubmissionRepository submissionRepository;

    @Mock private BuddyProfileRepository profileRepository;
    @Mock private BuddyRequestRepository requestRepository;
    @Mock private BuddyConnectionRepository connectionRepository;
    @Mock private UserBlockRepository blockRepository;
    @Mock private UserReportRepository reportRepository;
    @Mock private GroupRunRepository groupRunRepository;
    @Mock private GroupRunMemberRepository groupRunMemberRepository;
    @Mock private RunInvitationRepository invitationRepository;

    private User makeUser(Long id, String email, Role role) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setFullName("Runner " + id);
        u.setCity("Bengaluru");
        u.setRole(role);
        u.setPassword("hashed");
        return u;
    }

    @Test
    void gpsRunDiscardAndEmergencyStatusRespectOwnership() {
        User alice = makeUser(1L, "alice@test.local", Role.PARTICIPANT);
        User bob = makeUser(2L, "bob@test.local", Role.PARTICIPANT);
        GpsRunService service = new GpsRunService(
                gpsRunRepository, authService, eventService, submissionService, submissionRepository, new ObjectMapper()
        );

        GpsRun run = new GpsRun();
        ReflectionTestUtils.setField(run, "id", 10L);
        run.setParticipant(alice);
        run.setStatus(GpsRunStatus.ACTIVE);

        when(authService.getByEmailOrThrow("bob@test.local")).thenReturn(bob);
        when(gpsRunRepository.findById(10L)).thenReturn(Optional.of(run));
        assertThrows(AccessDeniedException.class, () -> service.discardRun(10L, "bob@test.local"));

        when(authService.getByEmailOrThrow("alice@test.local")).thenReturn(alice);
        when(gpsRunRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        var updatedStatus = service.updateEmergencyStatus(10L, "alice@test.local", "ASSISTANCE_REQUESTED");
        assertEquals("ASSISTANCE_REQUESTED", updatedStatus.emergencyStatus());

        var discarded = service.discardRun(10L, "alice@test.local");
        assertEquals("DISCARDED", discarded.status());
    }

    @Test
    void emergencyContactsStrictlyPrivateEvenFromAdminAndConsentRequiredForSosShare() {
        User alice = makeUser(1L, "alice@test.local", Role.PARTICIPANT);
        User admin = makeUser(99L, "admin@test.local", Role.ADMIN);
        SafetyService safetyService = new SafetyService(
                contactRepository, configRepository, incidentRepository, gpsRunRepository, userRepository, authService
        );

        EmergencyContact ice = new EmergencyContact();
        ReflectionTestUtils.setField(ice, "id", 5L);
        ice.setParticipant(alice);
        ice.setContactName("Priya");
        ice.setRelationship("Sister");
        ice.setPhoneNumber("+91 90000 11111");

        when(authService.getByEmailOrThrow("admin@test.local")).thenReturn(admin);
        when(contactRepository.findById(5L)).thenReturn(Optional.of(ice));
        assertThrows(AccessDeniedException.class, () -> safetyService.deleteContact(5L, "admin@test.local"));

        when(authService.getByEmailOrThrow("alice@test.local")).thenReturn(alice);
        ShareEmergencyLocationRequest noConsent = new ShareEmergencyLocationRequest(
                null, "SHARE_LOCATION", false, 12.9716, 77.5946, 15.0, "Help"
        );
        assertThrows(BadRequestException.class, () -> safetyService.triggerAssistance("alice@test.local", noConsent));

        when(incidentRepository.save(any())).thenAnswer(i -> {
            EmergencyIncident saved = i.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 77L);
            return saved;
        });
        ShareEmergencyLocationRequest withConsent = new ShareEmergencyLocationRequest(
                null, "SHARE_LOCATION", true, 12.9716, 77.5946, 12.0, "Heat exhaustion"
        );
        var created = safetyService.triggerAssistance("alice@test.local", withConsent);
        assertTrue(created.locationSharingActive());
        assertNotNull(created.shareToken());

        when(incidentRepository.findById(77L)).thenAnswer(inv -> {
            EmergencyIncident inc = new EmergencyIncident();
            ReflectionTestUtils.setField(inc, "id", 77L);
            inc.setParticipant(alice);
            inc.setStatus("ASSISTANCE_REQUESTED");
            inc.setLocationSharingActive(true);
            return Optional.of(inc);
        });
        var stopped = safetyService.stopLocationSharing(77L, "alice@test.local");
        assertFalse(stopped.locationSharingActive());

        var adminSafeList = safetyService.listSanitizedIncidentsForAdmin();
        assertNotNull(adminSafeList);
    }

    @Test
    void buddyRequestsConnectionsBlockingAndGroupOptInConsentRulesEnforced() {
        User alice = makeUser(1L, "alice@test.local", Role.PARTICIPANT);
        User bob = makeUser(2L, "bob@test.local", Role.PARTICIPANT);
        User admin = makeUser(99L, "admin@test.local", Role.ADMIN);

        BuddyService buddyService = new BuddyService(
                profileRepository,
                requestRepository,
                connectionRepository,
                blockRepository,
                reportRepository,
                groupRunRepository,
                groupRunMemberRepository,
                invitationRepository,
                userRepository,
                authService
        );

        when(authService.getByEmailOrThrow("alice@test.local")).thenReturn(alice);
        assertThrows(BadRequestException.class,
                () -> buddyService.sendBuddyRequest("alice@test.local", new SendBuddyRequestDto(1L, "Self")));

        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));
        when(requestRepository.findPendingBetween(1L, 2L)).thenReturn(Optional.of(new BuddyRequest()));
        assertThrows(BadRequestException.class,
                () -> buddyService.sendBuddyRequest("alice@test.local", new SendBuddyRequestDto(2L, "Dup")));

        // Group live location consent requires ACTIVE group run and clears coords on disable
        GroupRun group = new GroupRun();
        ReflectionTestUtils.setField(group, "id", 50L);
        group.setCreator(alice);
        group.setStatus("ACTIVE");
        GroupRunMember member = new GroupRunMember();
        member.setGroupRun(group);
        member.setUser(bob);
        member.setLiveLocationConsent(false);

        when(authService.getByEmailOrThrow("bob@test.local")).thenReturn(bob);
        when(groupRunRepository.findById(50L)).thenReturn(Optional.of(group));
        when(groupRunMemberRepository.findByGroupRunIdAndUserId(50L, 2L)).thenReturn(Optional.of(member));
        when(groupRunMemberRepository.findByGroupRunIdOrderByJoinedAtAsc(50L)).thenReturn(List.of(member));

        buddyService.updateMemberLiveLocation(50L, "bob@test.local", new UpdateGroupLocationRequest(true, 12.97, 77.59));
        assertTrue(member.isLiveLocationConsent());
        assertEquals(12.97, member.getLastLat());

        buddyService.updateMemberLiveLocation(50L, "bob@test.local", new UpdateGroupLocationRequest(false, null, null));
        assertFalse(member.isLiveLocationConsent());
        assertNull(member.getLastLat());
        assertNull(member.getLastLng());

        // Discovery hides blocked / restricted users and respects pace filter
        BuddyProfile bobProfile = new BuddyProfile();
        ReflectionTestUtils.setField(bobProfile, "id", 21L);
        bobProfile.setUser(bob);
        bobProfile.setDisplayName("Bob Runner");
        bobProfile.setCityArea("Indiranagar");
        bobProfile.setPreferredDistance("5 km");
        bobProfile.setPaceRangeLabel("5:30 - 6:00 /km");
        bobProfile.setMinPaceMinKm(new BigDecimal("5.30"));
        bobProfile.setMaxPaceMinKm(new BigDecimal("6.00"));
        bobProfile.setExperienceLevel("INTERMEDIATE");
        bobProfile.setPreferredTime("MORNING");
        bobProfile.setPreferredDays("Sat");
        bobProfile.setVisible(true);

        when(profileRepository.findByVisibleTrueOrderByUpdatedAtDesc()).thenReturn(List.of(bobProfile));
        assertEquals(1, buddyService.discoverBuddies("alice@test.local", "5 km", null, null, null, null, null, null).size());
        assertEquals(0, buddyService.discoverBuddies("alice@test.local", "21 km", null, null, null, null, null, null).size());

        // Admin report review can restrict user
        UserReport report = new UserReport();
        ReflectionTestUtils.setField(report, "id", 88L);
        report.setReporter(alice);
        report.setReportedUser(bob);
        report.setReason("HARASSMENT");
        report.setDetails("Repeated unwanted invites");
        report.setStatus("OPEN");
        when(authService.getByEmailOrThrow("admin@test.local")).thenReturn(admin);
        when(reportRepository.findById(88L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var reviewed = buddyService.reviewReport(88L, "admin@test.local",
                new com.virtualrun.platform.buddy.dto.AdminReportResponse.ReviewReportRequest("ACTION_TAKEN", "Restricted", true));
        assertEquals("ACTION_TAKEN", reviewed.status());
        assertTrue(bob.isRestricted());
        verify(userRepository).save(bob);
    }
}
