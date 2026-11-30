package com.virtualrun.platform.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.virtualrun.platform.auth.AuthController;
import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.auth.dto.AuthResponse;
import com.virtualrun.platform.auth.dto.UserProfileResponse;
import com.virtualrun.platform.certificate.AdminCertificateController;
import com.virtualrun.platform.certificate.CertificateController;
import com.virtualrun.platform.certificate.CertificateService;
import com.virtualrun.platform.certificate.dto.CertificateResponse;
import com.virtualrun.platform.certificate.dto.CertificateVerificationResponse;
import com.virtualrun.platform.community.AdminCommunityController;
import com.virtualrun.platform.community.CommunityController;
import com.virtualrun.platform.community.CommunityService;
import com.virtualrun.platform.config.SecurityConfig;
import com.virtualrun.platform.event.AdminEventController;
import com.virtualrun.platform.event.EventController;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.event.dto.EventResponse;
import com.virtualrun.platform.gps.GpsRunController;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.leaderboard.LeaderboardController;
import com.virtualrun.platform.leaderboard.LeaderboardService;
import com.virtualrun.platform.leaderboard.dto.LeaderboardEntryResponse;
import com.virtualrun.platform.registration.AdminRegistrationController;
import com.virtualrun.platform.registration.RegistrationController;
import com.virtualrun.platform.registration.RegistrationService;
import com.virtualrun.platform.registration.dto.AdminRegistrationResponse;
import com.virtualrun.platform.registration.dto.RegistrationResponse;
import com.virtualrun.platform.security.CustomUserDetailsService;
import com.virtualrun.platform.security.JwtAuthenticationFilter;
import com.virtualrun.platform.security.JwtService;
import com.virtualrun.platform.submission.AdminSubmissionController;
import com.virtualrun.platform.submission.RunSubmissionController;
import com.virtualrun.platform.submission.RunSubmissionService;
import com.virtualrun.platform.submission.dto.AdminSubmissionResponse;
import com.virtualrun.platform.submission.dto.RunSubmissionResponse;
import com.virtualrun.platform.user.AdminDashboardController;
import com.virtualrun.platform.user.AdminParticipantController;
import com.virtualrun.platform.user.AdminParticipantService;
import com.virtualrun.platform.user.dto.AdminOverviewStatsResponse;
import com.virtualrun.platform.user.dto.AdminParticipantResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {
        AuthController.class,
        EventController.class,
        AdminEventController.class,
        RegistrationController.class,
        RunSubmissionController.class,
        AdminSubmissionController.class,
        AdminDashboardController.class,
        AdminParticipantController.class,
        AdminRegistrationController.class,
        AdminCertificateController.class,
        AdminCommunityController.class,
        CommunityController.class,
        GpsRunController.class,
        LeaderboardController.class,
        CertificateController.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "app.cors.allowed-origins=http://localhost:8080"
})
class VirtualRunApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private RegistrationService registrationService;

    @MockitoBean
    private RunSubmissionService submissionService;

    @MockitoBean
    private LeaderboardService leaderboardService;

    @MockitoBean
    private CertificateService certificateService;

    @MockitoBean
    private AdminParticipantService adminParticipantService;

    @MockitoBean
    private CommunityService communityService;

    @MockitoBean
    private GpsRunService gpsRunService;

    @Test
    void registerCreatesParticipantAccount() throws Exception {
        UserProfileResponse profile = new UserProfileResponse(
                1L, "Aarav Mehta", "aarav@example.com", "Bengaluru", "PARTICIPANT", LocalDate.now()
        );
        when(authService.registerParticipant(any()))
                .thenReturn(new AuthResponse("jwt-token", "Bearer", 86400000L, profile));

        String body = """
                {
                  "fullName": "Aarav Mehta",
                  "email": "aarav@example.com",
                  "city": "Bengaluru",
                  "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.user.role").value("PARTICIPANT"));
    }

    @Test
    void registerRejectsInvalidEmailAndShortPassword() throws Exception {
        String body = """
                {
                  "fullName": "A",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    void loginReturnsJwtToken() throws Exception {
        UserProfileResponse profile = new UserProfileResponse(
                1L, "Aarav Mehta", "aarav@example.com", "Bengaluru", "PARTICIPANT", LocalDate.now()
        );
        when(authService.login(any()))
                .thenReturn(new AuthResponse("jwt-token", "Bearer", 86400000L, profile));

        String body = """
                {
                  "email": "aarav@example.com",
                  "password": "StrongPassword123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    void publicEventsAndLeaderboardAreAccessibleWithoutAuth() throws Exception {
        when(eventService.listAllEvents()).thenReturn(List.of(
                new EventResponse(
                        1L, "Coastal Horizon", "Winter Series", "Run 10K anywhere",
                        LocalDate.now(), LocalDate.now().plusDays(14), "OPEN", 10L, List.of("5K", "10K")
                )
        ));
        when(leaderboardService.getVerifiedLeaderboard(null, null)).thenReturn(List.of(
                new LeaderboardEntryResponse(
                        1, "Elena Vance", "Seattle", 1L, "Coastal Horizon", "10K",
                        new BigDecimal("10.04"), "00:41:18", "4:07 /km", LocalDate.now()
                )
        ));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Coastal Horizon"));

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1));
    }

    @Test
    void adminEndpointsRejectParticipantsWithForbidden() throws Exception {
        String eventJson = """
                {
                  "title": "Spring Classic",
                  "subtitle": "Series",
                  "description": "Official 10K virtual challenge",
                  "startDate": "2026-12-01",
                  "endDate": "2026-12-31",
                  "distances": ["5K", "10K"]
                }
                """;

        mockMvc.perform(post("/api/admin/events")
                        .with(user("runner@example.com").roles("PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/admin/submissions")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/participants")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/certificates")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/stats")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/registrations")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/community/activities/1/impact")
                        .with(user("runner@example.com").roles("PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"treesPlanted\":10}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/gps-runs/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointsAllowAdminRole() throws Exception {
        when(eventService.createEvent(any())).thenReturn(
                new EventResponse(
                        2L, "Spring Classic", "Series", "Official 10K virtual challenge",
                        LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31),
                        "OPEN", 0L, List.of("5K", "10K")
                )
        );
        when(submissionService.reviewSubmission(eq(10L), eq("admin@example.com"), any()))
                .thenReturn(new AdminSubmissionResponse(
                        10L, "Aarav Mehta", "aarav@example.com", "Spring Classic", "10K",
                        new BigDecimal("10.05"), "00:46:50", "4:40 /km",
                        LocalDate.of(2026, 11, 20), "APPROVED", "/api/files/proofs/a.png", "Verified"
                ));

        String eventJson = """
                {
                  "title": "Spring Classic",
                  "subtitle": "Series",
                  "description": "Official 10K virtual challenge",
                  "startDate": "2026-12-01",
                  "endDate": "2026-12-31",
                  "distances": ["5K", "10K"]
                }
                """;

        mockMvc.perform(post("/api/admin/events")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Spring Classic"));

        mockMvc.perform(patch("/api/admin/submissions/10")
                        .with(user("admin@example.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"note\":\"Verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        when(adminParticipantService.listParticipants()).thenReturn(List.of(
                new AdminParticipantResponse(1L, "Aarav Mehta", "aarav@example.com", "Bengaluru",
                        "PARTICIPANT", LocalDate.now(), 1L, 1L, new BigDecimal("10.05"), 1L)
        ));
        when(certificateService.listAllIssuedCertificates()).thenReturn(List.of(
                new CertificateResponse(1L, "SP-2026-00010", LocalDate.now(), "Aarav Mehta",
                        "Spring Classic", "10K", new BigDecimal("10.05"), "00:46:50", LocalDate.now())
        ));

        mockMvc.perform(get("/api/admin/participants")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("aarav@example.com"));

        mockMvc.perform(get("/api/admin/certificates")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].certificateNumber").value("SP-2026-00010"));

        when(adminParticipantService.getOverviewStats()).thenReturn(
                new AdminOverviewStatsResponse(5L, 2L, 1L, 0L, 4L, 1L, 2L, 1L, 6L, 2L)
        );
        when(registrationService.listAdminRegistrations(null)).thenReturn(List.of(
                new AdminRegistrationResponse(1L, 2L, "Spring Classic", 1L, "Aarav Mehta",
                        "aarav@example.com", "Bengaluru", "10K", LocalDate.now(), "2026-12-01 – 2026-12-31", "OPEN")
        ));

        mockMvc.perform(get("/api/admin/stats")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalParticipants").value(5));

        mockMvc.perform(get("/api/admin/registrations")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].selectedDistance").value("10K"));
    }

    @Test
    void participantCanRegisterSubmitRunAndReadCertificates() throws Exception {
        when(registrationService.registerForEvent(eq("runner@example.com"), any()))
                .thenReturn(new RegistrationResponse(
                        5L, 1L, "Coastal Horizon", "10K", LocalDate.now(), "2026-11-01 – 2026-12-31"
                ));

        when(submissionService.submitRun(
                eq("runner@example.com"), eq(1L), eq("10K"),
                eq(new BigDecimal("10.10")), eq(2800L), any(), any(), any()
        )).thenReturn(new RunSubmissionResponse(
                10L, 1L, "Coastal Horizon", "10K", new BigDecimal("10.10"),
                "00:46:40", 2800L, "4:37 /km", LocalDate.now(),
                "PENDING", null, null, "/api/files/proofs/proof.png"
        ));

        when(certificateService.listParticipantCertificates("runner@example.com"))
                .thenReturn(List.of(new CertificateResponse(
                        1L, "SP-2026-00010", LocalDate.now(), "Aarav Mehta",
                        "Coastal Horizon", "10K", new BigDecimal("10.10"),
                        "00:46:40", LocalDate.now()
                )));

        mockMvc.perform(post("/api/registrations")
                        .with(user("runner@example.com").roles("PARTICIPANT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\":1,\"selectedDistance\":\"10K\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.selectedDistance").value("10K"));

        MockMultipartFile file = new MockMultipartFile(
                "proofScreenshot", "watch.png", "image/png", new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/runs")
                        .file(file)
                        .param("eventId", "1")
                        .param("category", "10K")
                        .param("distanceKm", "10.10")
                        .param("durationSeconds", "2800")
                        .param("runDate", LocalDate.now().toString())
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/api/certificates/my")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].certificateNumber").value("SP-2026-00010"));

        when(certificateService.generatePdfForCertificate("SP-2026-00010", "runner@example.com"))
                .thenReturn("%PDF-1.4 sample".getBytes());

        mockMvc.perform(get("/api/certificates/SP-2026-00010/pdf")
                        .with(user("runner@example.com").roles("PARTICIPANT")))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(get("/api/certificates/SP-2026-00010/pdf"))
                .andExpect(status().isUnauthorized());

        when(certificateService.verifyCertificatePublic("SP-2026-00010"))
                .thenReturn(new CertificateVerificationResponse(
                        true, "SP-2026-00010", "Aarav Mehta", "Coastal Horizon", "10K",
                        new BigDecimal("10.10"), "00:46:40", LocalDate.now(), LocalDate.now()
                ));

        mockMvc.perform(get("/api/certificates/verify/SP-2026-00010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.certificateNumber").value("SP-2026-00010"));

        // Malformed JSON and invalid enum query parameters must return 400 Bad Request (not 500)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/admin/submissions?status=INVALID_ENUM")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
