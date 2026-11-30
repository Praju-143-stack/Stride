package com.virtualrun.platform.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.certificate.Certificate;
import com.virtualrun.platform.certificate.CertificatePdfService;
import com.virtualrun.platform.certificate.CertificateRepository;
import com.virtualrun.platform.certificate.CertificateService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.event.Event;
import com.virtualrun.platform.event.EventRepository;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.event.EventStatus;
import com.virtualrun.platform.event.dto.EventResponse;
import com.virtualrun.platform.leaderboard.LeaderboardService;
import com.virtualrun.platform.leaderboard.dto.LeaderboardEntryResponse;
import com.virtualrun.platform.registration.EventRegistration;
import com.virtualrun.platform.registration.EventRegistrationRepository;
import com.virtualrun.platform.registration.RegistrationService;
import com.virtualrun.platform.registration.dto.CreateRegistrationRequest;
import com.virtualrun.platform.storage.ProofStorageService;
import com.virtualrun.platform.submission.dto.ReviewSubmissionRequest;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RunSubmissionAndLeaderboardServiceTest {

    @Mock
    private RunSubmissionRepository submissionRepository;

    @Mock
    private EventRegistrationRepository registrationRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private AuthService authService;

    @Mock
    private EventService eventService;

    @Mock
    private ProofStorageService storageService;

    @Mock
    private CertificateService certificateService;

    @InjectMocks
    private RunSubmissionService submissionService;

    @Test
    void submitRunRequiresExistingEventRegistration() {
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(participant);
        when(eventService.findEntityById(1L)).thenReturn(event);
        when(registrationRepository.findByParticipantIdAndEventId(1L, 1L)).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile("proofScreenshot", "p.png", "image/png", new byte[]{1, 2});

        assertThrows(BadRequestException.class, () -> submissionService.submitRun(
                "runner@example.com", 1L, "10K", new BigDecimal("10.00"),
                2700L, LocalDate.now(), null, file
        ));
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submitRunBlocksDuplicatePendingOrApprovedSubmission() {
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);
        EventRegistration registration = buildRegistration(participant, event, "10K");

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(participant);
        when(eventService.findEntityById(1L)).thenReturn(event);
        when(registrationRepository.findByParticipantIdAndEventId(1L, 1L)).thenReturn(Optional.of(registration));
        when(submissionRepository.existsByParticipantIdAndEventIdAndCategoryAndVerificationStatusIn(
                eq(1L), eq(1L), eq("10K"), anyList()
        )).thenReturn(true);

        MockMultipartFile file = new MockMultipartFile("proofScreenshot", "p.png", "image/png", new byte[]{1, 2});

        assertThrows(ConflictException.class, () -> submissionService.submitRun(
                "runner@example.com", 1L, "10K", new BigDecimal("10.00"),
                2700L, LocalDate.now(), null, file
        ));
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submitRunRejectsCategoryMismatchDistanceShortfallAndOutOfWindowDate() {
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);
        EventRegistration registration = buildRegistration(participant, event, "10K");
        MockMultipartFile file = new MockMultipartFile("proofScreenshot", "p.png", "image/png", new byte[]{1, 2});

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(participant);
        when(eventService.findEntityById(1L)).thenReturn(event);
        when(registrationRepository.findByParticipantIdAndEventId(1L, 1L)).thenReturn(Optional.of(registration));

        // Registered for 10K but submitting 5K
        assertThrows(BadRequestException.class, () -> submissionService.submitRun(
                "runner@example.com", 1L, "5K", new BigDecimal("5.20"),
                1500L, LocalDate.now(), null, file
        ));

        // Distance below 10.00 km minimum for 10K
        assertThrows(BadRequestException.class, () -> submissionService.submitRun(
                "runner@example.com", 1L, "10K", new BigDecimal("8.50"),
                2400L, LocalDate.now(), null, file
        ));

        // Date prior to event startDate
        assertThrows(BadRequestException.class, () -> submissionService.submitRun(
                "runner@example.com", 1L, "10K", new BigDecimal("10.10"),
                2700L, LocalDate.now().minusDays(30), null, file
        ));
    }

    @Test
    void proofStorageRejectsSpoofedContentTypeAndAcceptsRealPng(@TempDir Path tempDir) {
        ProofStorageService realStorage = new ProofStorageService(tempDir.toString());

        MockMultipartFile spoofed = new MockMultipartFile(
                "proofScreenshot", "evil.png", "image/png", "<script>alert(1)</script>".getBytes()
        );
        assertThrows(BadRequestException.class, () -> realStorage.storeProofImage(spoofed));

        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        MockMultipartFile validPng = new MockMultipartFile(
                "proofScreenshot", "watch.png", "image/png", pngHeader
        );
        String stored = realStorage.storeProofImage(validPng);
        assertTrue(stored.endsWith(".png"));
    }

    @Test
    void approvingSubmissionAutomaticallyIssuesCertificate() {
        User admin = buildUser(99L, "admin@example.com", Role.ADMIN);
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);

        RunSubmission submission = new RunSubmission();
        submission.setParticipant(participant);
        submission.setEvent(event);
        submission.setCategory("10K");
        submission.setDistance(new BigDecimal("10.05"));
        submission.setDurationSeconds(2800L);
        submission.setRunningDate(LocalDate.now());
        submission.setProofImagePath("proof.png");

        when(submissionRepository.findById(10L)).thenReturn(Optional.of(submission));
        when(authService.getByEmailOrThrow("admin@example.com")).thenReturn(admin);
        when(submissionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(certificateService.issueForApprovedSubmission(submission)).thenReturn(new Certificate());

        var result = submissionService.reviewSubmission(
                10L, "admin@example.com", new ReviewSubmissionRequest(VerificationStatus.APPROVED, "Verified")
        );

        assertEquals("APPROVED", result.status());
        verify(certificateService).issueForApprovedSubmission(submission);
    }

    @Test
    void rejectingSubmissionRequiresNoteAndDoesNotIssueCertificate() {
        assertThrows(BadRequestException.class, () -> submissionService.reviewSubmission(
                10L, "admin@example.com", new ReviewSubmissionRequest(VerificationStatus.REJECTED, "no")
        ));
        verify(certificateService, never()).issueForApprovedSubmission(any());
    }

    @Test
    void leaderboardDeduplicatesSameParticipantAndExcludesUnapprovedSubmissions() {
        User runner1 = buildUser(1L, "runner1@example.com", Role.PARTICIPANT);
        User runner2 = buildUser(2L, "runner2@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);

        RunSubmission runner1Fast = buildSubmission(runner1, event, "10K", 2400L, VerificationStatus.APPROVED);
        RunSubmission runner1Duplicate = buildSubmission(runner1, event, "10K", 2600L, VerificationStatus.APPROVED);
        RunSubmission runner2Pending = buildSubmission(runner2, event, "10K", 2100L, VerificationStatus.PENDING);

        when(submissionRepository.findApprovedForLeaderboard(1L, "10K"))
                .thenReturn(List.of(runner2Pending, runner1Fast, runner1Duplicate));

        LeaderboardService leaderboardService = new LeaderboardService(submissionRepository);
        List<LeaderboardEntryResponse> entries = leaderboardService.getVerifiedLeaderboard(1L, "10K");

        assertEquals(1, entries.size());
        assertEquals(1, entries.get(0).rank());
        assertEquals("00:40:00", entries.get(0).duration());
    }

    @Test
    void certificatePdfEnforcesEligibilityAndGeneratesValidPdfBytes() {
        User owner = buildUser(1L, "owner@example.com", Role.PARTICIPANT);
        User other = buildUser(2L, "other@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);
        RunSubmission approved = buildSubmission(owner, event, "10K", 2700L, VerificationStatus.APPROVED);

        Certificate cert = new Certificate();
        cert.setParticipant(owner);
        cert.setEvent(event);
        cert.setSubmission(approved);
        cert.setCertificateNumber("SP-2026-00001");
        cert.setIssueDate(LocalDate.now());

        CertificatePdfService pdfService = new CertificatePdfService();
        CertificateService certSvc = new CertificateService(certificateRepository, authService, pdfService);

        when(certificateRepository.findByCertificateNumber("SP-2026-00001")).thenReturn(Optional.of(cert));
        when(authService.getByEmailOrThrow("owner@example.com")).thenReturn(owner);
        when(authService.getByEmailOrThrow("other@example.com")).thenReturn(other);

        assertThrows(AccessDeniedException.class,
                () -> certSvc.generatePdfForCertificate("SP-2026-00001", "other@example.com"));

        byte[] pdfBytes = certSvc.generatePdfForCertificate("SP-2026-00001", "owner@example.com");
        String header = new String(pdfBytes, 0, Math.min(5, pdfBytes.length), StandardCharsets.US_ASCII);
        assertTrue(pdfBytes.length > 500);
        assertEquals("%PDF-", header);
    }

    @Test
    void listEventsUsesSingleGroupedCountQuery() {
        Event event = buildEvent(7L);
        when(eventRepository.findAllByOrderByStartDateDesc()).thenReturn(List.of(event));
        when(registrationRepository.countGroupedByEventId()).thenReturn(List.<Object[]>of(new Object[]{7L, 14L}));

        EventService svc = new EventService(
                eventRepository, registrationRepository, submissionRepository, certificateRepository
        );
        List<EventResponse> results = svc.listAllEvents();

        assertEquals(1, results.size());
        assertEquals(14L, results.get(0).participantsCount());
        verify(registrationRepository, never()).countByEventId(any());
    }

    @Test
    void listParticipantSubmissionsBatchesCertificatesWithoutNPlusOneQueries() {
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event event = buildEvent(1L);
        RunSubmission sub = buildSubmission(participant, event, "10K", 2600L, VerificationStatus.APPROVED);
        ReflectionTestUtils.setField(sub, "id", 55L);

        Certificate cert = new Certificate();
        cert.setParticipant(participant);
        cert.setEvent(event);
        cert.setSubmission(sub);
        cert.setCertificateNumber("SP-2026-00055");

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(participant);
        when(certificateRepository.findByParticipantIdOrderByIssueDateDesc(1L)).thenReturn(List.of(cert));
        when(submissionRepository.findByParticipantIdOrderBySubmittedAtDesc(1L)).thenReturn(List.of(sub));

        var responses = submissionService.listParticipantSubmissions("runner@example.com");
        assertEquals(1, responses.size());
        assertEquals("SP-2026-00055", responses.get(0).certificateCode());
        verify(certificateRepository, never()).findBySubmissionId(any());
    }

    @Test
    void registrationRejectsEventWhoseEndDatePassed() {
        User participant = buildUser(1L, "runner@example.com", Role.PARTICIPANT);
        Event expired = buildEvent(9L);
        expired.setEndDate(LocalDate.now().minusDays(1));

        when(authService.getByEmailOrThrow("runner@example.com")).thenReturn(participant);
        when(eventService.findEntityById(9L)).thenReturn(expired);

        RegistrationService regSvc = new RegistrationService(registrationRepository, authService, eventService);
        assertThrows(BadRequestException.class,
                () -> regSvc.registerForEvent("runner@example.com", new CreateRegistrationRequest(9L, "10K")));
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

    private static Event buildEvent(Long id) {
        Event e = new Event();
        ReflectionTestUtils.setField(e, "id", id);
        e.setEventName("Coastal Horizon");
        e.setDescription("Virtual 10K event");
        e.setTargetDistance("5K,10K");
        e.setStartDate(LocalDate.now().minusDays(1));
        e.setEndDate(LocalDate.now().plusDays(10));
        e.setStatus(EventStatus.OPEN);
        return e;
    }

    private static RunSubmission buildSubmission(
            User participant,
            Event event,
            String category,
            long durationSeconds,
            VerificationStatus status
    ) {
        RunSubmission s = new RunSubmission();
        s.setParticipant(participant);
        s.setEvent(event);
        s.setCategory(category);
        s.setDistance(new BigDecimal("10.05"));
        s.setDurationSeconds(durationSeconds);
        s.setRunningDate(LocalDate.now());
        s.setProofImagePath("proof.png");
        s.setVerificationStatus(status);
        return s;
    }

    private static EventRegistration buildRegistration(User participant, Event event, String distance) {
        EventRegistration reg = new EventRegistration();
        reg.setParticipant(participant);
        reg.setEvent(event);
        reg.setSelectedDistance(distance);
        return reg;
    }
}
