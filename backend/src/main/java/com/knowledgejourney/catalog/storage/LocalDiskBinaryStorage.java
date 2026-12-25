package com.knowledgejourney.catalog.storage;

import com.knowledgejourney.common.exception.AppException;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class LocalDiskBinaryStorage implements BinaryStorage {

    private static final Map<String, String> SUPPORTED_TYPES = Map.of(
            "pdf", "application/pdf",
            "epub", "application/epub+zip",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "webp", "image/webp"
    );

    private final Path baseDirectory;
    private final long maxSizeBytes;

    public LocalDiskBinaryStorage(
            @Value("${app.storage.local-root:./storage/catalog-files}") String localRoot,
            @Value("${app.storage.max-file-size-bytes:52428800}") long maxSizeBytes
    ) {
        this.baseDirectory = Paths.get(localRoot).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeBytes;
        try {
            Files.createDirectories(this.baseDirectory);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to create storage directory: " + this.baseDirectory, ex);
        }
    }

    @Override
    public StoredObject save(MultipartFile upload, String namespace) {
        if (upload == null || upload.isEmpty()) {
            throw new BadRequestException("Uploaded file must not be empty");
        }
        if (upload.getSize() > maxSizeBytes) {
            throw new AppException(HttpStatus.CONTENT_TOO_LARGE, "Uploaded file exceeds maximum allowed size");
        }

        String safeName = cleanOriginalName(upload.getOriginalFilename());
        String ext = extensionOf(safeName);
        String mimeType = SUPPORTED_TYPES.get(ext);
        if (mimeType == null) {
            throw new BadRequestException("Unsupported file extension. Allowed: pdf, epub, png, jpg, jpeg, webp");
        }

        byte[] signature = readPrefix(upload, 12);
        if (!hasValidSignature(ext, signature)) {
            throw new BadRequestException("File content signature does not match extension ." + ext);
        }

        String cleanNamespace = namespace.replaceAll("[^a-zA-Z0-9_-]", "");
        String storageKey = cleanNamespace + "/" + UUID.randomUUID() + "." + ext;
        Path destination = resolveWithinRoot(storageKey);

        try {
            Files.createDirectories(destination.getParent());
            try (InputStream stream = upload.getInputStream()) {
                Files.copy(stream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredObject(storageKey, safeName, mimeType, upload.getSize());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to write uploaded file to storage", ex);
        }
    }

    @Override
    public Resource open(String storageKey) {
        Path file = resolveWithinRoot(storageKey);
        if (!Files.exists(file) || !Files.isReadable(file)) {
            throw new NotFoundException("Stored file could not be found");
        }
        try {
            return new UrlResource(file.toUri());
        } catch (MalformedURLException ex) {
            throw new NotFoundException("Stored file could not be opened");
        }
    }

    @Override
    public void remove(String storageKey) {
        Path file = resolveWithinRoot(storageKey);
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // File may already have been removed externally
        }
    }

    private Path resolveWithinRoot(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new BadRequestException("Storage key must not be blank");
        }
        Path candidate = baseDirectory.resolve(storageKey).normalize();
        if (!candidate.startsWith(baseDirectory)) {
            throw new BadRequestException("Invalid storage path");
        }
        return candidate;
    }

    private String cleanOriginalName(String rawName) {
        String filename = (rawName == null || rawName.isBlank()) ? "attachment" : Paths.get(rawName).getFileName().toString();
        String sanitized = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        return sanitized.length() > 200 ? sanitized.substring(sanitized.length() - 200) : sanitized;
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private byte[] readPrefix(MultipartFile file, int length) {
        try (InputStream stream = file.getInputStream()) {
            byte[] buffer = new byte[length];
            int count = stream.read(buffer);
            return count <= 0 ? new byte[0] : Arrays.copyOf(buffer, count);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to inspect uploaded file bytes", ex);
        }
    }

    private boolean hasValidSignature(String ext, byte[] bytes) {
        return switch (ext) {
            case "pdf" -> bytes.length >= 4 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
            case "epub" -> bytes.length >= 4 && bytes[0] == 0x50 && bytes[1] == 0x4B && bytes[2] == 0x03 && bytes[3] == 0x04;
            case "png" -> bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
            case "jpg", "jpeg" -> bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            case "webp" -> bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }
}
