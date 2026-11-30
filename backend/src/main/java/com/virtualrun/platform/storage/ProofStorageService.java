package com.virtualrun.platform.storage;

import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores and serves participant activity proof screenshots safely within the configured upload root,
 * verifying both MIME types and binary magic-byte signatures.
 */
@Service
public class ProofStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final Map<String, String> ALLOWED_MIME_EXTENSIONS = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp"
    );

    private final Path uploadRoot;

    public ProofStorageService(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeProofImage(MultipartFile file) {
        return storeValidatedImage(file, uploadRoot, "Proof screenshot");
    }

    public String storeActivityImage(MultipartFile file) {
        Path activityDir = uploadRoot.resolve("activities").normalize();
        return storeValidatedImage(file, activityDir, "Activity image");
    }

    public Resource loadActivityImageAsResource(String filename) {
        Path activityDir = uploadRoot.resolve("activities").normalize();
        return loadFromDirectory(activityDir, filename, "Activity image");
    }

    public Resource loadAsResource(String filename) {
        return loadFromDirectory(uploadRoot, filename, "Proof image");
    }

    private String storeValidatedImage(MultipartFile file, Path targetDir, String label) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file is required.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException(label + " exceeds the 5 MB limit.");
        }

        String contentType = file.getContentType();
        String extension = contentType != null ? ALLOWED_MIME_EXTENSIONS.get(contentType.toLowerCase()) : null;
        if (extension == null) {
            throw new BadRequestException("Only PNG, JPEG, and WEBP images are allowed.");
        }

        try {
            byte[] header = new byte[12];
            int bytesRead;
            try (InputStream probe = file.getInputStream()) {
                bytesRead = probe.read(header);
            }
            if (!matchesMagicBytes(extension, header, bytesRead)) {
                throw new BadRequestException("Uploaded file content does not match a valid PNG, JPEG, or WEBP image.");
            }

            String storedFilename = UUID.randomUUID() + extension;
            Files.createDirectories(targetDir);
            Path destination = resolveSafePath(targetDir, storedFilename);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store " + label.toLowerCase() + " safely.", ex);
        }
    }

    private Resource loadFromDirectory(Path baseDir, String filename, String label) {
        if (filename == null || filename.isBlank() || filename.contains("..")) {
            throw new ResourceNotFoundException(label + " not found.");
        }
        try {
            Path filePath = resolveSafePath(baseDir, filename);
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException(label + " not found: " + filename);
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException(label + " not found: " + filename);
        }
    }

    public String detectMediaType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private boolean matchesMagicBytes(String extension, byte[] header, int length) {
        if (".png".equals(extension)) {
            return length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A;
        }
        if (".jpg".equals(extension)) {
            return length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
        }
        if (".webp".equals(extension)) {
            return length >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
        }
        return false;
    }

    private Path resolveSafePath(Path baseDir, String filename) {
        Path normalizedBase = baseDir.toAbsolutePath().normalize();
        Path resolved = normalizedBase.resolve(filename).normalize();
        if (!resolved.startsWith(normalizedBase)) {
            throw new BadRequestException("Invalid file path.");
        }
        return resolved;
    }
}
