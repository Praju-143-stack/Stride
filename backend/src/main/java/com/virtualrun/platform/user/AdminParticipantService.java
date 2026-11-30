package com.virtualrun.platform.user;

import com.virtualrun.platform.certificate.CertificateRepository;
import com.virtualrun.platform.event.EventRepository;
import com.virtualrun.platform.event.EventStatus;
import com.virtualrun.platform.registration.EventRegistrationRepository;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.VerificationStatus;
import com.virtualrun.platform.user.dto.AdminOverviewStatsResponse;
import com.virtualrun.platform.user.dto.AdminParticipantResponse;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provides administrator directory views of registered platform accounts and verified activity totals.
 */
@Service
public class AdminParticipantService {

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final RunSubmissionRepository submissionRepository;
    private final CertificateRepository certificateRepository;

    public AdminParticipantService(
            UserRepository userRepository,
            EventRepository eventRepository,
            EventRegistrationRepository registrationRepository,
            RunSubmissionRepository submissionRepository,
            CertificateRepository certificateRepository
    ) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.submissionRepository = submissionRepository;
        this.certificateRepository = certificateRepository;
    }

    @Transactional(readOnly = true)
    public AdminOverviewStatsResponse getOverviewStats() {
        return new AdminOverviewStatsResponse(
                userRepository.countByRole(Role.PARTICIPANT),
                eventRepository.countByStatus(EventStatus.OPEN),
                eventRepository.countByStatus(EventStatus.CLOSED),
                eventRepository.countByStatus(EventStatus.UPCOMING),
                submissionRepository.count(),
                submissionRepository.countByVerificationStatus(VerificationStatus.PENDING),
                submissionRepository.countByVerificationStatus(VerificationStatus.APPROVED),
                submissionRepository.countByVerificationStatus(VerificationStatus.REJECTED),
                registrationRepository.count(),
                certificateRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public List<AdminParticipantResponse> listParticipants() {
        List<User> users = userRepository.findAllByOrderByRegistrationDateDesc();

        Map<Long, Long> registrationsByUser = toCountMap(registrationRepository.countGroupedByParticipantId());
        Map<Long, Long> certsByUser = toCountMap(certificateRepository.countGroupedByParticipantId());

        Map<Long, Long> approvedCountByUser = new HashMap<>();
        Map<Long, BigDecimal> approvedKmByUser = new HashMap<>();
        for (Object[] row : submissionRepository.summarizeApprovedGroupedByParticipant()) {
            Long userId = (Long) row[0];
            approvedCountByUser.put(userId, ((Number) row[1]).longValue());
            approvedKmByUser.put(userId, row[2] instanceof BigDecimal bd ? bd : new BigDecimal(row[2].toString()));
        }

        return users.stream()
                .map(u -> AdminParticipantResponse.from(
                        u,
                        registrationsByUser.getOrDefault(u.getId(), 0L),
                        approvedCountByUser.getOrDefault(u.getId(), 0L),
                        approvedKmByUser.getOrDefault(u.getId(), BigDecimal.ZERO),
                        certsByUser.getOrDefault(u.getId(), 0L)
                ))
                .toList();
    }

    private static Map<Long, Long> toCountMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
