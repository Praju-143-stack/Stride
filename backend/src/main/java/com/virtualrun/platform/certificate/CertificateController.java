package com.virtualrun.platform.certificate;

import com.virtualrun.platform.certificate.dto.CertificateResponse;
import com.virtualrun.platform.certificate.dto.CertificateVerificationResponse;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/my")
    public ResponseEntity<List<CertificateResponse>> listMyCertificates(Authentication authentication) {
        return ResponseEntity.ok(certificateService.listParticipantCertificates(authentication.getName()));
    }

    @GetMapping("/verify/{certificateNumber}")
    public ResponseEntity<CertificateVerificationResponse> verifyCertificate(
            @PathVariable String certificateNumber
    ) {
        return ResponseEntity.ok(certificateService.verifyCertificatePublic(certificateNumber));
    }

    @GetMapping("/{certificateNumber}")
    public ResponseEntity<CertificateResponse> getCertificate(
            @PathVariable String certificateNumber,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                certificateService.getByCertificateNumber(certificateNumber, authentication.getName())
        );
    }

    @GetMapping("/{certificateNumber}/pdf")
    public ResponseEntity<byte[]> downloadCertificatePdf(
            @PathVariable String certificateNumber,
            Authentication authentication
    ) {
        byte[] pdfBytes = certificateService.generatePdfForCertificate(
                certificateNumber,
                authentication.getName()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("certificate-" + certificateNumber.trim() + ".pdf")
                        .build()
        );
        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }
}
