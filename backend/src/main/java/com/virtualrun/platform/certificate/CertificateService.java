package com.virtualrun.platform.certificate;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.certificate.dto.CertificateResponse;
import com.virtualrun.platform.certificate.dto.CertificateVerificationResponse;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.submission.RunSubmission;
import com.virtualrun.platform.submission.VerificationStatus;
import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final AuthService authService;
    private final CertificatePdfService pdfService;

    public CertificateService(
            CertificateRepository certificateRepository,
            AuthService authService,
            CertificatePdfService pdfService
    ) {
        this.certificateRepository = certificateRepository;
        this.authService = authService;
        this.pdfService = pdfService;
    }

    @Transactional
    public Certificate issueForApprovedSubmission(RunSubmission submission) {
        if (submission.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new IllegalStateException("Certificates can only be issued for approved submissions.");
        }
        return certificateRepository.findBySubmissionId(submission.getId())
                .orElseGet(() -> {
                    Certificate cert = new Certificate();
                    cert.setParticipant(submission.getParticipant());
                    cert.setEvent(submission.getEvent());
                    cert.setSubmission(submission);
                    cert.setIssueDate(LocalDate.now());
                    cert.setCertificateNumber(generateCertificateNumber(submission));
                    return certificateRepository.save(cert);
                });
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listParticipantCertificates(String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        return certificateRepository.findByParticipantIdOrderByIssueDateDesc(participant.getId())
                .stream()
                .filter(cert -> cert.getSubmission().getVerificationStatus() == VerificationStatus.APPROVED)
                .map(CertificateResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> listAllIssuedCertificates() {
        return certificateRepository.findAllByOrderByIssueDateDescIdDesc()
                .stream()
                .filter(cert -> cert.getSubmission().getVerificationStatus() == VerificationStatus.APPROVED)
                .map(CertificateResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CertificateResponse getByCertificateNumber(String certificateNumber, String requesterEmail) {
        Certificate cert = findEligibleCertificateOrThrow(certificateNumber);
        assertRequesterEligible(cert, requesterEmail);
        return CertificateResponse.from(cert);
    }

    @Transactional(readOnly = true)
    public byte[] generatePdfForCertificate(String certificateNumber, String requesterEmail) {
        Certificate cert = findEligibleCertificateOrThrow(certificateNumber);
        assertRequesterEligible(cert, requesterEmail);
        return pdfService.renderCertificatePdf(cert);
    }

    @Transactional(readOnly = true)
    public CertificateVerificationResponse verifyCertificatePublic(String certificateNumber) {
        Certificate cert = findEligibleCertificateOrThrow(certificateNumber);
        return CertificateVerificationResponse.from(cert);
    }

    private Certificate findEligibleCertificateOrThrow(String certificateNumber) {
        String normalized = certificateNumber != null ? certificateNumber.trim() : "";
        Certificate cert = certificateRepository.findByCertificateNumber(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found: " + normalized));

        if (cert.getSubmission().getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new AccessDeniedException("This certificate is not eligible because the run is not verified.");
        }
        return cert;
    }

    private void assertRequesterEligible(Certificate cert, String requesterEmail) {
        User requester = authService.getByEmailOrThrow(requesterEmail);
        boolean isOwner = cert.getParticipant().getId().equals(requester.getId());
        boolean isAdmin = requester.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("Only the eligible participant or an administrator can access this certificate.");
        }
    }

    private String generateCertificateNumber(RunSubmission submission) {
        int year = LocalDate.now().getYear();
        return String.format("SP-%d-%05d", year, submission.getId());
    }
}
