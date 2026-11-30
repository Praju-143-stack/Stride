package com.virtualrun.platform.certificate.dto;

import com.virtualrun.platform.certificate.Certificate;
import com.virtualrun.platform.submission.RunFormatUtil;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CertificateVerificationResponse(
        boolean valid,
        String certificateNumber,
        String participantName,
        String eventTitle,
        String category,
        BigDecimal distanceKm,
        String officialDuration,
        LocalDate completionDate,
        LocalDate issueDate
) {
    public static CertificateVerificationResponse from(Certificate cert) {
        return new CertificateVerificationResponse(
                true,
                cert.getCertificateNumber(),
                cert.getParticipant().getFullName(),
                cert.getEvent().getEventName(),
                cert.getSubmission().getCategory(),
                cert.getSubmission().getDistance(),
                RunFormatUtil.formatDuration(cert.getSubmission().getDurationSeconds()),
                cert.getSubmission().getRunningDate(),
                cert.getIssueDate()
        );
    }
}
