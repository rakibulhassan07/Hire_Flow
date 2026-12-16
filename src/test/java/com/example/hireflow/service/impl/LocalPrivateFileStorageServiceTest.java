package com.example.hireflow.service.impl;

import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class LocalPrivateFileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesValidPdfAndValidDocxInsidePrivateRoot() throws Exception {
        LocalPrivateFileStorageService storage = new LocalPrivateFileStorageService(
                tempDir.resolve("resumes").toString(),
                tempDir.resolve("logos").toString(),
                5_242_880L,
                2_097_152L
        );

        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdfFile = new MockMultipartFile("file", "my resume!.pdf", "application/pdf", pdfBytes);

        FileStorageService.StoredFile storedPdf = storage.storeResume(pdfFile);
        assertTrue(storedPdf.storageKey().endsWith(".pdf"));
        assertEquals("my_resume_.pdf", storedPdf.sanitizedFilename());
        assertEquals("application/pdf", storedPdf.contentType());
        assertTrue(Files.exists(tempDir.resolve("resumes").resolve(storedPdf.storageKey())));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("word/document.xml"));
            zos.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile docxFile = new MockMultipartFile(
                "file",
                "cv.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                baos.toByteArray()
        );
        FileStorageService.StoredFile storedDocx = storage.storeResume(docxFile);
        assertTrue(storedDocx.storageKey().endsWith(".docx"));
        assertTrue(Files.exists(tempDir.resolve("resumes").resolve(storedDocx.storageKey())));

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile pngFile = new MockMultipartFile("file", "logo.png", "image/png", pngBytes);
        FileStorageService.StoredFile storedLogo = storage.storeCompanyLogo(pngFile);
        assertTrue(storedLogo.storageKey().endsWith(".png"));
        assertTrue(Files.exists(tempDir.resolve("logos").resolve(storedLogo.storageKey())));
    }

    @Test
    void rejectsSpoofedPdfExtensionAndExecutableAndTraversal() throws Exception {
        LocalPrivateFileStorageService storage = new LocalPrivateFileStorageService(
                tempDir.resolve("resumes").toString(),
                tempDir.resolve("logos").toString(),
                1024L,
                1024L
        );

        MockMultipartFile fakePdf = new MockMultipartFile("file", "malware.pdf", "application/pdf", "MZ-not-a-pdf".getBytes());
        assertThrows(BadRequestException.class, () -> storage.storeResume(fakePdf));

        MockMultipartFile exeFile = new MockMultipartFile("file", "shell.exe", "application/octet-stream", "MZ".getBytes());
        assertThrows(BadRequestException.class, () -> storage.storeResume(exeFile));

        MockMultipartFile traversal = new MockMultipartFile("file", "../../etc/passwd.pdf", "application/pdf", "%PDF-1.4".getBytes());
        assertThrows(BadRequestException.class, () -> storage.storeResume(traversal));

        ByteArrayOutputStream fakeZip = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(fakeZip)) {
            zos.putNextEntry(new ZipEntry("payload.txt"));
            zos.write("not-docx".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        MockMultipartFile fakeDocx = new MockMultipartFile("file", "fake.docx", "application/zip", fakeZip.toByteArray());
        assertThrows(BadRequestException.class, () -> storage.storeResume(fakeDocx));

        MockMultipartFile oversized = new MockMultipartFile("file", "big.pdf", "application/pdf", new byte[2048]);
        assertThrows(BadRequestException.class, () -> storage.storeResume(oversized));

        assertThrows(BadRequestException.class, () -> storage.loadAsResource("../secret.pdf"));
    }
}
