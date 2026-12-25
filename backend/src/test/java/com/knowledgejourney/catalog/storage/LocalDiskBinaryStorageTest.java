package com.knowledgejourney.catalog.storage;

import com.knowledgejourney.catalog.storage.BinaryStorage.StoredObject;
import com.knowledgejourney.common.exception.AppException;
import com.knowledgejourney.common.exception.BadRequestException;
import com.knowledgejourney.common.exception.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalDiskBinaryStorageTest {

    private static final byte[] SAMPLE_PDF = "%PDF-1.4\n% sample\n".getBytes();
    private static final byte[] SAMPLE_PNG = new byte[]{
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };

    @TempDir
    Path tempDir;

    @Test
    void savesOpensAndRemovesValidFiles() throws Exception {
        LocalDiskBinaryStorage storage = new LocalDiskBinaryStorage(tempDir.toString(), 1024);
        MockMultipartFile pdf = new MockMultipartFile("file", "../guide (1).pdf", "application/pdf", SAMPLE_PDF);

        StoredObject stored = storage.save(pdf, "resource-1");

        assertThat(stored.storageKey()).startsWith("resource-1/").endsWith(".pdf");
        assertThat(stored.safeOriginalName()).isEqualTo("guide__1_.pdf");
        assertThat(stored.detectedMimeType()).isEqualTo("application/pdf");
        assertThat(stored.sizeBytes()).isEqualTo(SAMPLE_PDF.length);

        Resource resource = storage.open(stored.storageKey());
        assertThat(resource.exists()).isTrue();

        storage.remove(stored.storageKey());
        assertThat(Files.exists(tempDir.resolve(stored.storageKey()))).isFalse();
        assertThatThrownBy(() -> storage.open(stored.storageKey()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void savesValidPngImage() {
        LocalDiskBinaryStorage storage = new LocalDiskBinaryStorage(tempDir.toString(), 1024);
        MockMultipartFile png = new MockMultipartFile("file", "cover.png", "image/png", SAMPLE_PNG);

        StoredObject stored = storage.save(png, "resource-2");
        assertThat(stored.detectedMimeType()).isEqualTo("image/png");
    }

    @Test
    void rejectsUnsupportedExtensionAndMismatchedSignature() {
        LocalDiskBinaryStorage storage = new LocalDiskBinaryStorage(tempDir.toString(), 1024);

        MockMultipartFile script = new MockMultipartFile("file", "run.sh", "text/plain", "#!/bin/sh".getBytes());
        assertThatThrownBy(() -> storage.save(script, "resource-1"))
                .isInstanceOf(BadRequestException.class);

        MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes());
        assertThatThrownBy(() -> storage.save(fakePdf, "resource-1"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsOversizedFileAndPathTraversalKey() {
        LocalDiskBinaryStorage storage = new LocalDiskBinaryStorage(tempDir.toString(), 8);

        MockMultipartFile pdf = new MockMultipartFile("file", "big.pdf", "application/pdf", SAMPLE_PDF);
        assertThatThrownBy(() -> storage.save(pdf, "resource-1"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("maximum allowed size");

        assertThatThrownBy(() -> storage.open("../secret.txt"))
                .isInstanceOf(BadRequestException.class);
    }
}
