package com.knowledgejourney.catalog.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface BinaryStorage {

    record StoredObject(String storageKey, String safeOriginalName, String detectedMimeType, long sizeBytes) {
    }

    StoredObject save(MultipartFile upload, String namespace);

    Resource open(String storageKey);

    void remove(String storageKey);
}
