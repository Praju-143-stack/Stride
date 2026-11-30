package com.virtualrun.platform.certificate.dto;

import com.virtualrun.platform.certificate.Certificate;
import com.virtualrun.platform.submission.RunFormatUtil;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CertificateResponse(
        Long id,
        String certificateNumber,
        LocalDate issueDate,
        String participantName,
        String eventTitle,
        String category,
        BigDecimal distanceKm,
        String officialDuration,
        LocalDate runDate
) {
    public static CertificateResponse from(Certificate cert) {
        return new CertificateResponse(
                cert.getId(),
                cert.getCertificateNumber(),
                cert.getIssueDate(),
                cert.getParticipant().getFullName(),
                cert.getEvent().getEventName(),
                cert.getSubmission().getCategory(),
                cert.getSubmission().getDistance(),
                RunFormatUtil.formatDuration(cert.getSubmission().getDurationSeconds()),
                cert.getSubmission().getRunningDate()
        );
    }
}
