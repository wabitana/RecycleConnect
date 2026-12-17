package com.recycleconnect.utils;

import com.recycleconnect.exceptions.BadRequestException;
import com.recycleconnect.exceptions.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

public class LocalFileStorageService implements FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    private static final Set<String> ALLOWED_BUCKETS = Set.of("materials", "company-docs");

    private final Path baseDir;
    private final long maxFileSizeBytes;

    public LocalFileStorageService(Path baseDir, long maxFileSizeBytes) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
        try {
            for (String bucket : ALLOWED_BUCKETS) {
                Files.createDirectories(this.baseDir.resolve(bucket));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize upload directory: " + this.baseDir, ex);
        }
    }

    @Override
    public StoredFile save(String bucket, String originalFilename, String contentType, long size, InputStream data) {
        validateBucket(bucket);
        if (size <= 0 || size > maxFileSizeBytes) {
            throw new BadRequestException("File size must be between 1 byte and " + (maxFileSizeBytes / (1024 * 1024)) + " MB");
        }
        String ext = extractSafeExtension(originalFilename, contentType);
        String storedName = UUID.randomUUID() + ext;
        Path bucketDir = baseDir.resolve(bucket).normalize();
        Path target = bucketDir.resolve(storedName).normalize();
        if (!target.startsWith(bucketDir)) {
            throw new BadRequestException("Invalid file path");
        }
        try {
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
            long actualSize = Files.size(target);
            if (actualSize > maxFileSizeBytes) {
                Files.deleteIfExists(target);
                throw new BadRequestException("File exceeds maximum allowed size");
            }
            return new StoredFile(storedName, sanitizeFilename(originalFilename), contentType, actualSize, "LOCAL");
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    @Override
    public Path resolve(String bucket, String storedFilename) {
        validateBucket(bucket);
        if (storedFilename == null || storedFilename.isBlank() || storedFilename.contains("..") || storedFilename.contains("/") || storedFilename.contains("\\")) {
            throw new BadRequestException("Invalid filename");
        }
        Path bucketDir = baseDir.resolve(bucket).normalize();
        Path target = bucketDir.resolve(storedFilename).normalize();
        if (!target.startsWith(bucketDir) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new NotFoundException("File not found");
        }
        return target;
    }

    @Override
    public void delete(String bucket, String storedFilename) {
        try {
            validateBucket(bucket);
            if (storedFilename == null || storedFilename.contains("..")) {
                return;
            }
            Path bucketDir = baseDir.resolve(bucket).normalize();
            Path target = bucketDir.resolve(storedFilename).normalize();
            if (target.startsWith(bucketDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ex) {
            log.warn("Failed to delete file {}/{}: {}", bucket, storedFilename, ex.getMessage());
        }
    }

    private void validateBucket(String bucket) {
        if (bucket == null || !ALLOWED_BUCKETS.contains(bucket)) {
            throw new BadRequestException("Invalid storage bucket");
        }
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) {
            return "file";
        }
        String base = Path.of(name).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private String extractSafeExtension(String filename, String contentType) {
        if (contentType != null) {
            switch (contentType.toLowerCase()) {
                case "image/jpeg", "image/jpg" -> { return ".jpg"; }
                case "image/png" -> { return ".png"; }
                case "image/webp" -> { return ".webp"; }
                case "application/pdf" -> { return ".pdf"; }
                default -> { /* fallback below */ }
            }
        }
        if (filename != null) {
            String lower = filename.toLowerCase();
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return ".jpg";
            if (lower.endsWith(".png")) return ".png";
            if (lower.endsWith(".webp")) return ".webp";
            if (lower.endsWith(".pdf")) return ".pdf";
        }
        throw new BadRequestException("Unsupported file type");
    }
}
