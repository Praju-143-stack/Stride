package com.virtualrun.platform.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.virtualrun.platform.certificate.CertificateRepository;
import com.virtualrun.platform.config.AdminBootstrapRunner;
import com.virtualrun.platform.event.EventRepository;
import com.virtualrun.platform.event.EventStatus;
import com.virtualrun.platform.registration.EventRegistrationRepository;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.VerificationStatus;
import com.virtualrun.platform.user.AdminParticipantService;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import com.virtualrun.platform.user.dto.AdminOverviewStatsResponse;
import com.virtualrun.platform.user.dto.AdminParticipantResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminManagementTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private EventRegistrationRepository registrationRepository;

    @Mock
    private RunSubmissionRepository submissionRepository;

    @Mock
    private CertificateRepository certificateRepository;

    @Test
    void bootstrapCreatesAdminOnceAndSkipsDuplicatesIdempotently() {
        PasswordEncoder encoder = new BCryptPasswordEncoder(4);
        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                userRepository, encoder, "admin@stridepulse.local", "StrongAdminPass1!", "Race Admin"
        );

        when(userRepository.findByEmailIgnoreCase("admin@stridepulse.local")).thenReturn(Optional.empty());
        runner.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User created = captor.getValue();
        assertEquals(Role.ADMIN, created.getRole());
        assertEquals("admin@stridepulse.local", created.getEmail());

        // Second startup finds existing ADMIN and does not save a duplicate
        when(userRepository.findByEmailIgnoreCase("admin@stridepulse.local")).thenReturn(Optional.of(created));
        runner.run();
        verify(userRepository).save(any());
    }

    @Test
    void adminParticipantServiceAggregatesRegistrationsRunsAndCertificates() {
        User runner = new User();
        ReflectionTestUtils.setField(runner, "id", 10L);
        runner.setFullName("Runner One");
        runner.setEmail("runner1@example.com");
        runner.setCity("Mumbai");
        runner.setRole(Role.PARTICIPANT);

        when(userRepository.findAllByOrderByRegistrationDateDesc()).thenReturn(List.of(runner));
        when(registrationRepository.countGroupedByParticipantId()).thenReturn(List.<Object[]>of(new Object[]{10L, 2L}));
        when(certificateRepository.countGroupedByParticipantId()).thenReturn(List.<Object[]>of(new Object[]{10L, 1L}));
        when(submissionRepository.summarizeApprovedGroupedByParticipant())
                .thenReturn(List.<Object[]>of(new Object[]{10L, 1L, new BigDecimal("10.50")}));

        AdminParticipantService service = new AdminParticipantService(
                userRepository, eventRepository, registrationRepository, submissionRepository, certificateRepository
        );
        List<AdminParticipantResponse> list = service.listParticipants();

        assertEquals(1, list.size());
        assertEquals(2L, list.get(0).registrationsCount());
        assertEquals(1L, list.get(0).approvedRunsCount());
        assertEquals(new BigDecimal("10.50"), list.get(0).verifiedDistanceKm());
        assertEquals(1L, list.get(0).certificatesCount());
    }

    @Test
    void adminOverviewStatsReturnsLiveRepositoryCounts() {
        when(userRepository.countByRole(Role.PARTICIPANT)).thenReturn(12L);
        when(eventRepository.countByStatus(EventStatus.OPEN)).thenReturn(3L);
        when(eventRepository.countByStatus(EventStatus.CLOSED)).thenReturn(2L);
        when(eventRepository.countByStatus(EventStatus.UPCOMING)).thenReturn(1L);
        when(submissionRepository.count()).thenReturn(9L);
        when(submissionRepository.countByVerificationStatus(VerificationStatus.PENDING)).thenReturn(4L);
        when(submissionRepository.countByVerificationStatus(VerificationStatus.APPROVED)).thenReturn(4L);
        when(submissionRepository.countByVerificationStatus(VerificationStatus.REJECTED)).thenReturn(1L);
        when(registrationRepository.count()).thenReturn(15L);
        when(certificateRepository.count()).thenReturn(4L);

        AdminParticipantService service = new AdminParticipantService(
                userRepository, eventRepository, registrationRepository, submissionRepository, certificateRepository
        );
        AdminOverviewStatsResponse stats = service.getOverviewStats();

        assertEquals(12L, stats.totalParticipants());
        assertEquals(3L, stats.activeEvents());
        assertEquals(2L, stats.completedEvents());
        assertEquals(9L, stats.totalSubmissions());
        assertEquals(4L, stats.pendingVerifications());
        assertEquals(4L, stats.certificatesGenerated());
    }
}
