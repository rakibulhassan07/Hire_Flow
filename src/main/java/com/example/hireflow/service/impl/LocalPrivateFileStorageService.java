package com.example.hireflow.service.impl;

import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Private local filesystem storage outside static web root.
 * Validates size, filename safety, extension, and actual file magic bytes.
 */
@Service
public class LocalPrivateFileStorageService implements FileStorageService {

    private static final String PDF_MIME = "application/pdf";
    private static final String DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final String PNG_MIME = "image/png";
    private static final String JPEG_MIME = "image/jpeg";
    private static final String WEBP_MIME = "image/webp";

    private final Path rootDir;
    private final Path logosRootDir;
    private final long maxResumeBytes;
    private final long maxLogoBytes;

    public LocalPrivateFileStorageService(
            @Value("${app.storage.local-dir:storage/resumes}") String baseDir,
            @Value("${app.storage.logos-dir:storage/logos}") String logosDir,
            @Value("${app.storage.max-resume-bytes:5242880}") long maxResumeBytes,
            @Value("${app.storage.max-logo-bytes:2097152}") long maxLogoBytes
    ) {
        this.rootDir = Paths.get(baseDir).toAbsolutePath().normalize();
        this.logosRootDir = Paths.get(logosDir).toAbsolutePath().normalize();
        this.maxResumeBytes = maxResumeBytes;
        this.maxLogoBytes = maxLogoBytes;
    }

    @Override
    public StoredFile storeResume(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Resume file must not be empty");
        }
        if (file.getSize() > maxResumeBytes) {
            throw new BadRequestException("Resume file exceeds maximum allowed size of " + maxResumeBytes + " bytes");
        }

        String sanitizedName = sanitizeFilename(file.getOriginalFilename());
        String extension = extractExtension(sanitizedName);

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded resume file");
        }
        if (content.length == 0 || content.length > maxResumeBytes) {
            throw new BadRequestException("Invalid resume file size");
        }

        String verifiedMime = detectAndVerifyMimeType(extension, content);
        String storageKey = UUID.randomUUID() + "." + extension;

        try {
            Files.createDirectories(rootDir);
            Path target = resolveSafePath(storageKey);
            Files.copy(new ByteArrayInputStream(content), target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(storageKey, sanitizedName, verifiedMime, content.length);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store resume file", ex);
        }
    }

    @Override
    public StoredFile storeCompanyLogo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Logo file must not be empty");
        }
        if (file.getSize() > maxLogoBytes) {
            throw new BadRequestException("Logo file exceeds maximum allowed size of " + maxLogoBytes + " bytes");
        }
        String sanitizedName = sanitizeFilename(file.getOriginalFilename());
        String ext = extractLogoExtension(sanitizedName);

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded logo file");
        }
        if (content.length == 0 || content.length > maxLogoBytes) {
            throw new BadRequestException("Invalid logo file size");
        }

        String verifiedMime = detectAndVerifyLogoMimeType(ext, content);
        String storageKey = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(logosRootDir);
            Path target = resolveSafePath(logosRootDir, storageKey);
            Files.copy(new ByteArrayInputStream(content), target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredFile(storageKey, sanitizedName, verifiedMime, content.length);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store logo file", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        return loadFromRoot(rootDir, storageKey, "Resume file not found");
    }

    @Override
    public Resource loadLogoAsResource(String storageKey) {
        return loadFromRoot(logosRootDir, storageKey, "Company logo not found");
    }

    private Resource loadFromRoot(Path baseRoot, String storageKey, String notFoundMsg) {
        Path path = resolveSafePath(baseRoot, storageKey);
        if (!Files.exists(path) || !Files.isReadable(path)) {
            throw new ResourceNotFoundException(notFoundMsg);
        }
        try {
            return new UrlResource(path.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException(notFoundMsg);
        }
    }

    @Override
    public void deleteQuietly(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveSafePath(storageKey));
        } catch (IOException ignored) {
        }
    }

    private Path resolveSafePath(String storageKey) {
        return resolveSafePath(rootDir, storageKey);
    }

    private Path resolveSafePath(Path baseRoot, String storageKey) {
        if (storageKey == null || storageKey.isBlank() || storageKey.contains("..") || storageKey.contains("/") || storageKey.contains("\\")) {
            throw new BadRequestException("Invalid storage key");
        }
        Path resolved = baseRoot.resolve(storageKey).normalize();
        if (!resolved.startsWith(baseRoot)) {
            throw new BadRequestException("Invalid storage path");
        }
        return resolved;
    }

    private String extractLogoExtension(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx <= 0 || dotIdx == filename.length() - 1) {
            throw new BadRequestException("Logo must have a .png, .jpg, .jpeg, or .webp extension");
        }
        String ext = filename.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
        if (!ext.equals("png") && !ext.equals("jpg") && !ext.equals("jpeg") && !ext.equals("webp")) {
            throw new BadRequestException("Only PNG, JPEG, and WEBP logo files are supported");
        }
        return ext;
    }

    private String detectAndVerifyLogoMimeType(String ext, byte[] content) {
        if ("png".equals(ext)) {
            byte[] pngSig = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            if (content.length < pngSig.length || !startsWith(content, pngSig)) {
                throw new BadRequestException("File content does not match PNG format");
            }
            return PNG_MIME;
        }
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            byte[] jpgSig = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
            if (content.length < jpgSig.length || !startsWith(content, jpgSig)) {
                throw new BadRequestException("File content does not match JPEG format");
            }
            return JPEG_MIME;
        }
        // WEBP: RIFF....WEBP
        if (content.length < 12
                || content[0] != 'R' || content[1] != 'I' || content[2] != 'F' || content[3] != 'F'
                || content[8] != 'W' || content[9] != 'E' || content[10] != 'B' || content[11] != 'P') {
            throw new BadRequestException("File content does not match WEBP format");
        }
        return WEBP_MIME;
    }

    private String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new BadRequestException("Filename is required");
        }
        if (rawFilename.contains("..") || rawFilename.contains("\0")) {
            throw new BadRequestException("Invalid filename");
        }
        String baseName = Paths.get(rawFilename.replace('\\', '/')).getFileName().toString().trim();
        String cleaned = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || cleaned.length() > 255) {
            throw new BadRequestException("Invalid filename");
        }
        return cleaned;
    }

    private String extractExtension(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx <= 0 || dotIdx == filename.length() - 1) {
            throw new BadRequestException("Resume must have a .pdf or .docx extension");
        }
        String ext = filename.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
        if (!ext.equals("pdf") && !ext.equals("docx")) {
            throw new BadRequestException("Only PDF and DOCX resume files are supported");
        }
        return ext;
    }

    private String detectAndVerifyMimeType(String extension, byte[] content) {
        if ("pdf".equals(extension)) {
            byte[] pdfHeader = "%PDF-".getBytes(StandardCharsets.US_ASCII);
            if (content.length < pdfHeader.length || !startsWith(content, pdfHeader)) {
                throw new BadRequestException("File content does not match PDF format");
            }
            return PDF_MIME;
        }

        // DOCX is a ZIP container containing word/document.xml
        if (content.length < 4 || content[0] != 0x50 || content[1] != 0x4B || content[2] != 0x03 || content[3] != 0x04) {
            throw new BadRequestException("File content does not match DOCX format");
        }
        boolean hasWordDocumentXml = false;
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(content))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    hasWordDocumentXml = true;
                    break;
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Corrupted DOCX archive");
        }
        if (!hasWordDocumentXml) {
            throw new BadRequestException("File content is not a valid DOCX document");
        }
        return DOCX_MIME;
    }

    private boolean startsWith(byte[] content, byte[] prefix) {
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
