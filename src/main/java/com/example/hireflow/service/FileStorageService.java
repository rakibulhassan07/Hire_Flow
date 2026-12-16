package com.example.hireflow.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    StoredFile storeResume(MultipartFile file);

    StoredFile storeCompanyLogo(MultipartFile file);

    Resource loadAsResource(String storageKey);

    Resource loadLogoAsResource(String storageKey);

    void deleteQuietly(String storageKey);

    record StoredFile(
            String storageKey,
            String sanitizedFilename,
            String contentType,
            long sizeBytes
    ) {
    }
}
