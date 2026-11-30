package com.virtualrun.platform.storage;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/files")
public class ProofFileController {

    private final ProofStorageService storageService;

    public ProofFileController(ProofStorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping("/proofs/{filename}")
    public ResponseEntity<Resource> serveProof(@PathVariable String filename) {
        Resource resource = storageService.loadAsResource(filename);
        MediaType mediaType = MediaType.parseMediaType(storageService.detectMediaType(filename));
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(mediaType)
                .body(resource);
    }

    @GetMapping("/activities/{filename}")
    public ResponseEntity<Resource> serveActivityImage(@PathVariable String filename) {
        Resource resource = storageService.loadActivityImageAsResource(filename);
        MediaType mediaType = MediaType.parseMediaType(storageService.detectMediaType(filename));
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(mediaType)
                .body(resource);
    }
}
